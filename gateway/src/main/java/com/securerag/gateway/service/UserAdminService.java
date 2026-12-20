package com.securerag.gateway.service;

import com.securerag.gateway.dto.AdminUserSummary;
import com.securerag.gateway.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class UserAdminService {

    private final UserRepository userRepository;

    public UserAdminService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * this method retrives users from the database and converts each into a AdminUserSummery dto
     * individual code breakdown ;
     * findAllByOrderByUsernameAsc() : user in ascending order of there name 
     * stream: allows us to process each user individually 
     * .map: converts each entaty into dto , then convert it into list 
     * 
    
     */
    @Transactional(readOnly = true)
    public List<AdminUserSummary> listUsers() {
        return userRepository.findAllByOrderByUsernameAsc().stream()
                .map(AdminUserSummary::from)
                .toList();
    }
}

