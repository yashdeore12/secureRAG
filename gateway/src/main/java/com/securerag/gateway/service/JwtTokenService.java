package com.securerag.gateway.service;

import com.securerag.gateway.config.JwtProperties;
import lombok.RequiredArgsConstructor;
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
 * Why ONLY user ID (sub) in the token (plus standard iat/exp timestamps)?
 * - Role, groups, and clearance can change while a token is still valid. Keeping them OUT of the JWT
 *   and loading them from PostgreSQL on every request guarantees role and sharing changes apply immediately.
 * - Keeping tokens minimal also avoids leaking extra user attributes in client-held tokens.
 */
@Service
@RequiredArgsConstructor
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public IssuedToken issueToken(UUID userId) {
        Instant now = Instant.now();
        long expiresIn = jwtProperties.expirationSeconds();
        // Explicitly set HS256 in the JWS header so Nimbus signs with our symmetric SecretKey.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiresIn))
                .build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresIn);
    }

    public record IssuedToken(String token, long expiresIn) {
    }
}

