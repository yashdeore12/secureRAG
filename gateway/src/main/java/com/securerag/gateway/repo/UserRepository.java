package com.securerag.gateway.repo;

import com.securerag.gateway.security.AppUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JdbcTemplate-based repository for reading users and their group memberships from PostgreSQL.
 *
 * Why JdbcTemplate instead of JPA?
 * As noted in the SecureRAG system design (Section 5.3), explicit parameterized SQL keeps
 * security-critical identity and ACL queries completely transparent and prevents SQL injection.
 */
@Repository
public class UserRepository {

    private static final RowMapper<AppUser> APP_USER_ROW_MAPPER = (rs, rowNum) -> new AppUser(
            rs.getObject("id", UUID.class),
            rs.getString("username"),
            rs.getString("password_hash"),
            rs.getString("role"),
            rs.getShort("clearance"),
            rs.getBoolean("enabled")
    );

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<AppUser> findByUsername(String username) {
        List<AppUser> results = jdbcTemplate.query(
                "SELECT id, username, password_hash, role, clearance, enabled FROM app_user WHERE username = ?",
                APP_USER_ROW_MAPPER,
                username
        );
        return results.stream().findFirst();
    }

    public Optional<AppUser> findById(UUID id) {
        List<AppUser> results = jdbcTemplate.query(
                "SELECT id, username, password_hash, role, clearance, enabled FROM app_user WHERE id = ?",
                APP_USER_ROW_MAPPER,
                id
        );
        return results.stream().findFirst();
    }

    /**
     * Loads the user's current group names directly from PostgreSQL.
     * Called on every authenticated request so group/ACL changes apply immediately.
     */
    public List<String> findGroupNamesByUserId(UUID userId) {
        return jdbcTemplate.queryForList(
                """
                SELECT g.name
                FROM app_group g
                JOIN user_group ug ON ug.group_id = g.id
                WHERE ug.user_id = ?
                ORDER BY g.name
                """,
                String.class,
                userId
        );
    }

    public List<AppUser> findAll() {
        return jdbcTemplate.query(
                "SELECT id, username, password_hash, role, clearance, enabled FROM app_user ORDER BY username",
                APP_USER_ROW_MAPPER
        );
    }
}

