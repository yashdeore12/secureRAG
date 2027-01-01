package com.securerag.gateway.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * JPA entity mapped to the {@code app_user} table defined in V2__users_groups.sql.
 *
 * Why a class instead of a Java record?
 * Records are implicitly {@code final} and lack a no-argument constructor, so Hibernate
 * cannot use them as JPA entities.
 *
 * Security rule: NEVER return this entity directly from a controller — it holds
 * {@code passwordHash}. Always map to a response DTO (such as AdminUserSummary or UserMeResponse).
 */
@Entity
@Table(name = "app_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String role;

    @Column(nullable = false)
    private short clearance;

    @Column(nullable = false)
    private boolean enabled;

    // Mapped LAZY so Hibernate validates the user_group join table and allows JPQL joins.
    // Never call getGroups() outside a transaction (open-in-view=false would throw LazyInitializationException);
    // query group names directly via UserRepository.findGroupNamesByUserId instead.
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_group",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "group_id")
    )
    private Set<AppGroup> groups = new HashSet<>();
}

