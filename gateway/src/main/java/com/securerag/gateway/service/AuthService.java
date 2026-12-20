package com.securerag.gateway.service;

import com.securerag.gateway.config.JwtProperties;
import com.securerag.gateway.dto.LoginRequest;
import com.securerag.gateway.dto.LoginResponse;
import com.securerag.gateway.exception.InvalidCredentialsException;
import com.securerag.gateway.security.AppUserDetails;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/**
 * Orchestrates username/password login and JWT issuance.
 *
 * Keeping this in a service (instead of AuthController) lets non-HTTP callers
 * and tests reuse login logic directly without spinning up MVC or mocking HTTP responses.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            JwtProperties jwtProperties
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.jwtProperties = jwtProperties;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password())
            );
            AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
            String token = jwtTokenService.issueToken(principal.id(), principal.role());
            return new LoginResponse(token, "Bearer", jwtProperties.expirationSeconds());
        } catch (AuthenticationException ex) {
            // Convert all auth failures (missing user, bad password, disabled user)
            // into one generic exception so attackers cannot enumerate valid usernames.
            throw new InvalidCredentialsException();
        }
    }
}
