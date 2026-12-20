package com.securerag.gateway.security;

import com.securerag.gateway.entity.AppUser;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Adapts our {@link AppUser} JPA entity to Spring Security's {@link UserDetails} contract
 * during username/password authentication (POST /api/v1/auth/login).
 *
 * Why prefix the role with "ROLE_"?
 * Spring Security's {@code hasRole("ADMIN")} automatically checks for the authority "ROLE_ADMIN".
 */
public class AppUserDetails implements UserDetails {

    private final AppUser user;

    public AppUserDetails(AppUser user) {
        this.user = user;
    }

    public UUID id() {
        return user.getId();
    }

    public String role() {
        return user.getRole();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getUsername();
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled();
    }
}

