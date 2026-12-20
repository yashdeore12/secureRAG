package com.securerag.gateway.controller;

import com.securerag.gateway.dto.UserMeResponse;
import com.securerag.gateway.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected endpoint accessible to any authenticated user.
 */
@RestController
public class UserController {

    @GetMapping("/api/v1/users/me")
    public UserMeResponse me(@AuthenticationPrincipal AuthenticatedUser user) {
        // The AuthenticatedUser principal was populated by DatabaseJwtAuthenticationConverter,
        // so user.groups() reflects the latest group memberships from PostgreSQL.
        return new UserMeResponse(
                user.id(),
                user.username(),
                user.role(),
                user.clearance(),
                user.groups()
        );
    }
}

