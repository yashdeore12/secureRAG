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
 * 
 *
 * 
 * - Stateless JWT authentication: no HTTP sessions are created or stored on the server.
 * - Fail-closed default deny: any endpoint not explicitly listed below is rejected.
 * - OAuth2 Resource Server validates Bearer JWT signatures and expiration automatically
 *   before loads fresh groups from PostgreSQL.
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
        
        http.csrf(csrf -> csrf.disable());

       
        http.sessionManagement(session -> session.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS
        ));

        http.authorizeHttpRequests(auth -> auth
                
                .requestMatchers("/api/v1/ping", "/actuator/health").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                
                .requestMatchers(HttpMethod.GET, "/api/v1/users/me").authenticated()
                
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
        
                .anyRequest().denyAll()
        );

        
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
        );

        return http.build();
    }
}
