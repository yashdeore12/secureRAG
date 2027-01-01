package com.securerag.gateway.repo;

import com.securerag.gateway.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;


public interface UserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByUsername(String username);

    List<AppUser> findAllByOrderByUsernameAsc();

  
    @Query("SELECT g.name FROM AppUser u JOIN u.groups g WHERE u.id = :userId ORDER BY g.name")
    List<String> findGroupNamesByUserId(@Param("userId") UUID userId);
}
