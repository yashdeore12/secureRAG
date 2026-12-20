package com.securerag.gateway.service;

import com.securerag.gateway.dto.AdminUserSummary;
import com.securerag.gateway.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin use cases for inspecting users.
 *
 * Future note: add pagination when list endpoints grow beyond the six seeded personas.
 */
@Service
public class UserAdminService {

    private final UserRepository userRepository;

    public UserAdminService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Scopes a read-only database transaction to this service method.
     * Required as good practice because {@code spring.jpa.open-in-view=false} keeps
     * connections out of controllers; {@code readOnly = true} also skips Hibernate dirty-checking.
     */
    @Transactional(readOnly = true)
    public List<AdminUserSummary> listUsers() {
        return userRepository.findAllByOrderByUsernameAsc().stream()
                .map(AdminUserSummary::from)
                .toList();
    }
}
