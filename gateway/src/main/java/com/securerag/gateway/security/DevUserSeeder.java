package com.securerag.gateway.security;

import com.securerag.gateway.config.DevSeedProperties;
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
 * - Passwords come from environment variables via {@link DevSeedProperties} and are
 *   BCrypt-hashed before insertion; raw or hashed passwords are never logged.
 *
 * Why keep JdbcTemplate here after migrating UserRepository to JPA?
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
    private final DevSeedProperties devSeedProperties;

    public DevUserSeeder(
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            DevSeedProperties devSeedProperties
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.devSeedProperties = devSeedProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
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
            String rawPassword = devSeedProperties.resolvePassword(seedUser.username());
            String passwordHash = passwordEncoder.encode(rawPassword);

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

            UUID userId = jdbcTemplate.queryForObject(
                    "SELECT id FROM app_user WHERE username = ?",
                    UUID.class,
                    seedUser.username()
            );

            // 3. Link each persona to its assigned groups idempotently.
            for (String groupName : seedUser.groups()) {
                UUID groupId = jdbcTemplate.queryForObject(
                        "SELECT id FROM app_group WHERE name = ?",
                        UUID.class,
                        groupName
                );
                jdbcTemplate.update(
                        """
                        INSERT INTO user_group (user_id, group_id)
                        VALUES (?, ?)
                        ON CONFLICT (user_id, group_id) DO NOTHING
                        """,
                        userId,
                        groupId
                );
            }
        }
    }

    private record SeedUser(String username, String role, short clearance, List<String> groups) {
    }
}

