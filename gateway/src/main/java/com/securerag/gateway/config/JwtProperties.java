package com.securerag.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly typed binding for app.jwt.* properties.
 *
 * Why a record? Records are immutable by default, which is ideal for security configuration
 * that should never be mutated after startup.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationSeconds) {

    public JwtProperties {
        // Default to 15 minutes (900 seconds) if a non-positive value is supplied,
        // keeping access tokens short-lived to limit damage if a token leaks.
        if (expirationSeconds <= 0) {
            expirationSeconds = 900;
        }
    }
}

