package com.securerag.gateway.repo;

import com.securerag.gateway.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link AppUser} CRUD and identity lookups.
 *
 * Note on SQL injection: parameterized queries (bind parameters like {@code :userId} in JPQL/native SQL
 * or {@code ?} placeholders in JdbcTemplate) prevent SQL injection in both JPA and JDBC.
 */
public interface UserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByUsername(String username);

    List<AppUser> findAllByOrderByUsernameAsc();

    /**
     * Returns the user's current gr   cvbnkm,./1sfnv  cxoup names directly via a single JPQL JOIN query.
     *
     * Why NOT call {@code user.getGroups()} in DatabaseJwtAuthenticationConverter?
     * The converter runs outside a transaction and {@code spring.jpa.open-in-view=false} is set,
     * so touching a lazy collection there would throw {@code LazyInitializationException}.
     */
    @Query("SELECT g.name FROM AppUser u JOIN u.groups g WHERE u.id = :userId ORDER BY g.name")
    List<String> findGroupNamesByUserId(@Param("userId") UUID userId);
}
