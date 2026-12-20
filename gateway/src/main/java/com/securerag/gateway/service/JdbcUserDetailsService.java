package com.securerag.gateway.service;

import com.securerag.gateway.repo.UserRepository;
import com.securerag.gateway.security.AppUserDetails;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads user credentials from PostgreSQL via {@link UserRepository} (JdbcTemplate)
 * for Spring Security's {@code DaoAuthenticationProvider} during login.
 *
 * Throwing {@link UsernameNotFoundException} is caught inside Spring Security and converted
 * into a generic BadCredentialsException so login failures do not reveal whether a user exists.
 */
@Service
public class JdbcUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public JdbcUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(AppUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}

