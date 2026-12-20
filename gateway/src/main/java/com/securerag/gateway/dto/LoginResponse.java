package com.securerag.gateway.dto;

/**
 * Response payload returned by POST /api/v1/auth/login on successful authentication.
 */
public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}

