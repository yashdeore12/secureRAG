package com.securerag.gateway.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for POST /api/v1/auth/login.
 * {@code @NotBlank} rejects null, empty, or whitespace-only credentials with 400 Bad Request
 * before hitting the authentication manager or database.
 */
public record LoginRequest(
        @NotBlank String username,
        @NotBlank String password
) {
}

