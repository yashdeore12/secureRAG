package com.securerag.gateway.security;

import java.util.List;
import java.util.UUID;

/**
 * Request-scoped identity attached as the Spring Security principal on JWT-authenticated requests.
 *
 * Notice what is NOT here: passwordHash (never kept in request context).
 * Notice what IS here: groups loaded freshly from PostgreSQL on every request,
 * so ACL/sharing changes take effect on the very next query without re-issuing tokens.
 */
public record AuthenticatedUser(
        UUID id,
        String username,
        String role,
        short clearance,
        List<String> groups
) {
}

