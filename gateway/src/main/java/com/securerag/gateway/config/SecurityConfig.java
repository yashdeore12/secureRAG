package com.securerag.gateway.config;

import com.securerag.gateway.security.DatabaseJwtAuthenticationConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Central Spring Security configuration for the gateway.
 *
 * Key design choices:
 * - Stateless JWT authentication: no HTTP sessions are created or stored on the server.
 * - Fail-closed default deny: any endpoint not explicitly listed below is rejected.
 * - OAuth2 Resource Server validates Bearer JWT signatures and expiration automatically
 *   before {@link DatabaseJwtAuthenticationConverter} loads fresh groups from PostgreSQL.
 */
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        // BCrypt is a slow, salted adaptive password hash (matches FR-A1 in the system design).
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        // Spring Security 7 removed the no-arg DaoAuthenticationProvider constructor,
        // so pass UserDetailsService directly into the constructor.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DatabaseJwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {
        // CSRF protection targets cookie-based browser sessions; stateless Bearer JWT APIs disable it.
        http.csrf(csrf -> csrf.disable());

        // Never create an HttpSession — every request must authenticate via its own Bearer JWT.
        http.sessionManagement(session -> session.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS
        ));

        http.authorizeHttpRequests(auth -> auth
                // Public health/liveness and login endpoints
                .requestMatchers("/api/v1/ping", "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                // Any authenticated user (USER, CONTRIBUTOR, AUDITOR, ADMIN) can read their own profile
                .requestMatchers(HttpMethod.GET, "/api/v1/users/me").authenticated()
                // Admin-only routes require ROLE_ADMIN
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                // Deny everything else by default (fail-closed posture)
                .anyRequest().denyAll()
        );

        // Enable OAuth2 Resource Server JWT support using our HS256 JwtDecoder bean (from JwtConfig)
        // and our DB-backed converter that loads fresh user groups on every request.
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
        );

        return http.build();
    }
}
