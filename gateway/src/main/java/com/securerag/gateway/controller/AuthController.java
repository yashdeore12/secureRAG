package com.securerag.gateway.controller;

import com.securerag.gateway.dto.LoginRequest;
import com.securerag.gateway.dto.LoginResponse;
import com.securerag.gateway.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Thin HTTP adapter for POST /api/v1/auth/login.
 * Authentication, token issuance, and error decisions live in {@link AuthService}
 * and {@code GlobalExceptionHandler}.
 */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/v1/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}

