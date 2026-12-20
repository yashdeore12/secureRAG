package com.securerag.gateway.controller;

import com.securerag.gateway.dto.AdminUserSummary;
import com.securerag.gateway.service.UserAdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * for admin use only 
 * it will return list of users which admin can see ,as per dto allows it to see 
 
 **/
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
