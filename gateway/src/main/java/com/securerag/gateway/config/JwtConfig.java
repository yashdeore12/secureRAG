package com.securerag.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

/**
 * Configures symmetric HS256 JWT signing (JwtEncoder) and verification (JwtDecoder).
 *
 * The signing key is built via a private helper rather than exposed as a Spring bean
 * so no other component can autowire the raw {@link SecretKey}.
 * Failing fast on startup when JWT_SECRET is missing or shorter than 32 bytes prevents
 * accidentally running with a weak or empty signing key.
 */
@Configuration
public class JwtConfig {

    private static final int MIN_HS256_SECRET_BYTES = 32;

    @Bean
    JwtEncoder jwtEncoder(JwtProperties jwtProperties) {
        // NimbusJwtEncoder signs tokens using our HS256 secret key.
        return NimbusJwtEncoder.withSecretKey(buildSecretKey(jwtProperties))
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    JwtDecoder jwtDecoder(JwtProperties jwtProperties) {
        // Explicitly pin MacAlgorithm.HS256 so tokens claiming 'none' or another algorithm are rejected.
        return NimbusJwtDecoder.withSecretKey(buildSecretKey(jwtProperties))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    private SecretKey buildSecretKey(JwtProperties jwtProperties) {
        String secret = jwtProperties.secret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret is missing. Set the JWT_SECRET environment variable (at least 32 bytes for HS256).");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        // RFC 7518 Section 3.2 requires a key of at least 256 bits (32 bytes) for HS256.
        if (secretBytes.length < MIN_HS256_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be at least 32 bytes for HS256, but got " + secretBytes.length + " bytes.");
        }
        return new SecretKeySpec(secretBytes, "HmacSHA256");
    }
}

