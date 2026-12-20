package com.securerag.gateway.controller;

import com.securerag.gateway.config.JwtProperties;
import com.securerag.gateway.dto.LoginRequest;
import com.securerag.gateway.dto.LoginResponse;
import com.securerag.gateway.security.AppUserDetails;
import com.securerag.gateway.service.JwtTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Handles credential login and issues short-lived HS256 JWT access tokens.
 */
@RestController
public class AuthController {

    // Same generic error returned for wrong username, wrong password, or disabled account
    // so attackers cannot enumerate which usernames exist (mitigates T11 in the threat model).
    private static final Map<String, String> GENERIC_AUTH_ERROR =
            Map.of("error", "Invalid username or password");

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;

    public AuthController(
            AuthenticationManager authenticationManager,
            JwtTokenService jwtTokenService,
            JwtProperties jwtProperties
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenService = jwtTokenService;
        this.jwtProperties = jwtProperties;
    }

    @PostMapping("/api/v1/auth/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password())
            );
            AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
            String token = jwtTokenService.issueToken(principal.id(), principal.role());
            return ResponseEntity.ok(new LoginResponse(token, "Bearer", jwtProperties.expirationSeconds()));
        } catch (AuthenticationException ex) {
            // Never reveal whether the username was missing, the password was wrong, or the account was disabled.
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(GENERIC_AUTH_ERROR);
        }
    }
}

