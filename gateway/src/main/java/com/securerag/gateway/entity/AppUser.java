package com.securerag.gateway.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.Instant;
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

    // Populated by PostgreSQL's DEFAULT now(); Hibernate validates the column without overwriting it.
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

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

    protected AppUser() {
        // Required by JPA/Hibernate.
    }

    public AppUser(UUID id, String username, String passwordHash, String role, short clearance, boolean enabled) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.clearance = clearance;
        this.enabled = enabled;
    }

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getRole() {
        return role;
    }

    public short getClearance() {
        return clearance;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Set<AppGroup> getGroups() {
        return groups;
    }
}

