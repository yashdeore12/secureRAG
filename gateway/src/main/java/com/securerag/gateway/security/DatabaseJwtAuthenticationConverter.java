package com.securerag.gateway.security;

import com.securerag.gateway.entity.AppUser;
import com.securerag.gateway.repo.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Converts a verified JWT into a Spring Security {@link AbstractAuthenticationToken}
 * AFTER {@code JwtDecoder} has already validated the HS256 signature and expiration.
 *
 * Why query the database here on every request?
 * 1. Confirms the user still exists and is {@code enabled = true} (disabled users get 401 immediately).
 * 2. Loads the user's current groups from {@code user_group}/{@code app_group} so ACL/sharing
 *    changes take effect on the very next request without waiting for the JWT to expire.
 */
@Component
public class DatabaseJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    public DatabaseJwtAuthenticationConverter(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String subject = jwt.getSubject();
        String role = jwt.getClaimAsString("role");
        if (subject == null || subject.isBlank() || role == null || role.isBlank()) {
            throw new InvalidBearerTokenException("Invalid token claims");
        }

        UUID userId;
        try {
            userId = UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            throw new InvalidBearerTokenException("Invalid token subject");
        }

        AppUser user = userRepository.findById(userId)
                .filter(AppUser::isEnabled)
                .orElseThrow(() -> new InvalidBearerTokenException("User is disabled or not found"));

        List<String> groups = userRepository.findGroupNamesByUserId(user.getId());
        AuthenticatedUser principal = new AuthenticatedUser(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getClearance(),
                groups
        );

        // Build ROLE_<ROLE> authority from the DB-backed user role so role checks stay consistent.
        return new UsernamePasswordAuthenticationToken(
                principal,
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()))
        );
    }
}

