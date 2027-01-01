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
 * Spring Security configuration for the SecureRAG gateway.
 *
 * - Stateless JWT authentication: no HTTP sessions are created or stored on the server.
 * - Fail-closed default deny: any endpoint not explicitly listed below is rejected.
 * - OAuth2 Resource Server validates Bearer JWT signatures and expiration automatically
 *   before {@link DatabaseJwtAuthenticationConverter} loads the user's current role and
 *   groups from PostgreSQL.
 */
@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DatabaseJwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {
        // CSRF protection is unnecessary for stateless Bearer-token APIs (no session cookies).
        http.csrf(csrf -> csrf.disable());

        // Never create or look up HTTP sessions; every request authenticates via its Bearer JWT.
        http.sessionManagement(session -> session.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS
        ));

        // Explicit route authorization rules ending with fail-closed denyAll().
        http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/ping", "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/users/me").authenticated()
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().denyAll()
        );

        // Validate HS256 JWTs and resolve the live database principal on each request.
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
        );

        return http.build();
    }
}
