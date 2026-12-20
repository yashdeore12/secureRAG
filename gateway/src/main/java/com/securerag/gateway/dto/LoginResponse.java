package com.securerag.gateway.dto;


public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}

