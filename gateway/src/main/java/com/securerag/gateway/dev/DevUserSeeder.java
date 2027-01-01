package com.securerag.gateway.dev;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Dev-only startup runner that seeds the three groups and six synthetic personas
 * from Section 3.2 of the SecureRAG System Design document.
 *
 * Why {@code @Profile("dev")}?
 * - Test/demo accounts must NEVER be created automatically in production.
 * - The shared dev seed password comes from {@code app.dev-seed.default-password}
 *   ({@code DEV_SEED_DEFAULT_PASSWORD}) and is BCrypt-hashed before insertion;
 *   raw or hashed passwords are never logged.
 *
 * Why keep JdbcTemplate here (see ADR 008)?
 * - This seeder is dev-only and relies on PostgreSQL's {@code ON CONFLICT} upsert,
 *   which standard JPA cannot express directly.
 */
@Component
@Profile("dev")
public class DevUserSeeder implements ApplicationRunner {

    private static final List<String> SEED_GROUPS = List.of("hr", "finance", "engineering");

    private static final List<SeedUser> SEED_USERS = List.of(
            new SeedUser("alice", "USER", (short) 2, List.of("hr")),
            new SeedUser("bob", "USER", (short) 2, List.of("finance")),
            new SeedUser("carol", "USER", (short) 1, List.of("engineering")),
            new SeedUser("dave", "ADMIN", (short) 3, List.of("hr", "finance", "engineering")),
            new SeedUser("erin", "AUDITOR", (short) 2, List.of()),
            new SeedUser("mallory", "CONTRIBUTOR", (short) 1, List.of("engineering"))
    );

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final String defaultPassword;

    public DevUserSeeder(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            @Value("${app.dev-seed.default-password:}") String defaultPassword
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.defaultPassword = defaultPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (defaultPassword == null || defaultPassword.isBlank()) {
            throw new IllegalStateException(
                    "Missing dev seed password. Set DEV_SEED_DEFAULT_PASSWORD.");
        }

        // 1. Ensure groups exist idempotently (safe to restart the app repeatedly).
        for (String groupName : SEED_GROUPS) {
            jdbcTemplate.update(
                    "INSERT INTO app_group (id, name) VALUES (?, ?) ON CONFLICT (name) DO NOTHING",
                    UUID.randomUUID(),
                    groupName
            );
        }

        // 2. Upsert the six personas using BCrypt-hashed passwords from configuration.
        for (SeedUser seedUser : SEED_USERS) {
            String passwordHash = passwordEncoder.encode(defaultPassword);

            jdbcTemplate.update(
                    """
                    INSERT INTO app_user (id, username, password_hash, role, clearance, enabled)
                    VALUES (?, ?, ?, ?, ?, true)
                    ON CONFLICT (username) DO UPDATE SET
                        password_hash = EXCLUDED.password_hash,
                        role = EXCLUDED.role,
                        clearance = EXCLUDED.clearance,
                        enabled = EXCLUDED.enabled
                    """,
                    UUID.randomUUID(),
                    seedUser.username(),
                    passwordHash,
                    seedUser.role(),
                    seedUser.clearance()
            );

            // 3. Link each persona to its assigned groups in a single SQL statement.
            for (String groupName : seedUser.groups()) {
                jdbcTemplate.update(
                        """
                        INSERT INTO user_group (user_id, group_id)
                        SELECT u.id, g.id
                        FROM app_user u
                        CROSS JOIN app_group g
                        WHERE u.username = ? AND g.name = ?
                        ON CONFLICT (user_id, group_id) DO NOTHING
                        """,
                        seedUser.username(),
                        groupName
                );
            }
        }
    }

    private record SeedUser(String username, String role, short clearance, List<String> groups) {
    }
}

