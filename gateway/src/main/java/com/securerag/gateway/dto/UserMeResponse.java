package com.securerag.gateway.dto;

import java.util.List;
import java.util.UUID;

/**
 * Response payload for GET /api/v1/users/me.
 * Groups are loaded live from PostgreSQL on each request (not stored in the JWT).
 */
public record UserMeResponse(
        UUID id,
        String username,
        String role,
        short clearance,
        List<String> groups
) {
}

