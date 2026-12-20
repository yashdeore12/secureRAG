package com.securerag.gateway.service;

import com.securerag.gateway.config.JwtProperties;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Issues minimal, short-lived HS256-signed JWT access tokens.
 *
 * Why ONLY user ID (sub) and role in the token (plus standard iat/exp timestamps)?
 * - Groups and clearance can change while a token is still valid. Keeping groups OUT of the JWT
 *   and loading them from PostgreSQL on every request guarantees sharing changes apply immediately.
 * - Keeping tokens small also avoids leaking extra user attributes in client-held tokens.
 */
@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public JwtTokenService(JwtEncoder jwtEncoder, JwtProperties jwtProperties) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
    }

    public String issueToken(UUID userId, String role) {
        Instant now = Instant.now();
        // Explicitly set HS256 in the JWS header so Nimbus signs with our symmetric SecretKey.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .claim("role", role)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(jwtProperties.expirationSeconds()))
                .build();

        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}

