package com.securerag.gateway.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * JPA entity mapped to the {@code app_group} table defined in V2__users_groups.sql.
 *
 * Why a class instead of a Java record?
 * Hibernate needs a non-final class with a no-argument constructor so it can instantiate
 * entities via reflection and generate lazy proxies when needed.
 */
@Entity
@Table(name = "app_group")
public class AppGroup {

    @Id
    private UUID id;

    // Mapped as plain String (no @Lob) so PostgreSQL 'text' validates cleanly with ddl-auto=validate.
    @Column(nullable = false, unique = true)
    private String name;

    protected AppGroup() {
        // Required by JPA/Hibernate.
    }

    public AppGroup(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}

