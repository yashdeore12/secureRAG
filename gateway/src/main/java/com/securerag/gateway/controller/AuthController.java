package com.securerag.gateway.controller;

import com.securerag.gateway.dto.LoginRequest;
import com.securerag.gateway.dto.LoginResponse;
import com.securerag.gateway.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }


     //@Valid triggers validation , in dto we set fields in loginrequest as @notblank 
     //this valid will trigger and check it 
    @PostMapping("/api/v1/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
    
}

