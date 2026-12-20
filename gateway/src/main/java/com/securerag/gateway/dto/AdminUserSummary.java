package com.securerag.gateway.dto;

import com.securerag.gateway.entity.AppUser;

import java.util.UUID;


public record AdminUserSummary(
        UUID id,
        String username,
        String role,
        short clearance,
        boolean enabled
) {

    public static AdminUserSummary from(AppUser user) {
        return new AdminUserSummary(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.getClearance(),
                user.isEnabled()
        );
    }
}

