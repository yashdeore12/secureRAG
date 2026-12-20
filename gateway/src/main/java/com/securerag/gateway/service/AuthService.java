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

            //this line creates object containing username and password . it gives it to spring security
            //it tries to authenticate the user by using authentication provider such as dao authentication 
            
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password())
            );

            //if authentication is successful then we extract user details 
            AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();

            
            String token = jwtTokenService.issueToken(principal.id(), principal.role());
            return new LoginResponse(token, "Bearer", jwtProperties.expirationSeconds());
        } catch (AuthenticationException ex) {
        
            throw new InvalidCredentialsException();
        }
    }
}




/*
auth manager is interface . it takes user's credentials and try to authenticate them 
due to this we dont have to manually compare credentials from database 

authentication provider does the actual authentication. most common is dao authentication 
dao uses two things - userdetails service and password encoder 
userdetailsservice finds user by username in database 
 */

/*
jwt theory-
it consist of 3 parts header , payload and signature 
we are using hs256
which means same secret key is used for sign and verify tokens 


*/