package com.securerag.gateway.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{

        http.csrf(csrf ->csrf.disable());// this is cross-site request for

        http.sessionManagement(session ->session.sessionCreationPolicy(
                SessionCreationPolicy.STATELESS
        ));

        http.authorizeHttpRequests(auth->auth.requestMatchers("/api/v1/ping", "/actuator/health").permitAll());

        http.authorizeHttpRequests(auth->auth.anyRequest().denyAll());

        return http.build();



    }

}
