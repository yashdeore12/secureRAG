package com.securerag.gateway.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for POST /api/v1/auth/login.
 * {@code @NotBlank} rejects null, empty, or whitespace-only credentials, and {@code @Size}
 * caps input lengths (72 chars for password matches BCrypt's 72-byte limit and prevents
 * oversized-password DoS) with 400 Bad Request before hitting the authentication manager or database.
 */
public record LoginRequest(
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Size(max = 72) String password
) {
}

