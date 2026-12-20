package com.securerag.gateway.controller;

import com.securerag.gateway.dto.AdminUserSummary;
import com.securerag.gateway.service.UserAdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Thin HTTP adapter for admin-only user endpoints, protected by
 * {@code .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")} in {@code SecurityConfig}.
 */
@RestController
public class AdminController {

    private final UserAdminService userAdminService;

    public AdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping("/api/v1/admin/users")
    public List<AdminUserSummary> listUsers() {
        return userAdminService.listUsers();
    }
}
