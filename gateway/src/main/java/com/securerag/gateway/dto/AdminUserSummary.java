package com.securerag.gateway.dto;

import java.util.UUID;

/**
 * Safe summary returned by the admin-only endpoint GET /api/v1/admin/users.
 * Explicitly omits passwordHash so credential hashes are never exposed over HTTP.
 */
public record AdminUserSummary(
        UUID id,
        String username,
        String role,
        short clearance,
        boolean enabled
) {
}

