package com.securerag.gateway.controller;

import com.securerag.gateway.dto.AdminUserSummary;
import com.securerag.gateway.repo.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin-only endpoint protected by {@code .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")}
 * in {@code SecurityConfig}.
 */
@RestController
public class AdminController {

    private final UserRepository userRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/api/v1/admin/users")
    public List<AdminUserSummary> listUsers() {
        // Map to AdminUserSummary DTO so passwordHash is never serialized into the response.
        return userRepository.findAllByOrderByUsernameAsc().stream()
                .map(user -> new AdminUserSummary(
                        user.getId(),
                        user.getUsername(),
                        user.getRole(),
                        user.getClearance(),
                        user.isEnabled()
                ))
                .toList();
    }
}

