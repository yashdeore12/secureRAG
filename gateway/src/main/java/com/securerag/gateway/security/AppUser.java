package com.securerag.gateway.security;

import java.util.UUID;

/**
 * Immutable projection of a row from the {@code app_user} table.
 * Matches the columns defined in V2__users_groups.sql.
 */
public record AppUser(
        UUID id,
        String username,
        String passwordHash,
        String role,
        short clearance,
        boolean enabled
) {
}

