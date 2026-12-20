package com.securerag.gateway.security;

import com.securerag.gateway.repo.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads {@code AppUser} entities from PostgreSQL via Spring Data JPA's {@link UserRepository}
 * for Spring Security's {@code DaoAuthenticationProvider} during login.
 *
 * Lives in {@code security} next to {@link AppUserDetails} because it is Spring Security plumbing.
 * Throwing {@link UsernameNotFoundException} is caught inside Spring Security and converted
 * into a generic BadCredentialsException so login failures do not reveal whether a user exists.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public AppUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByUsername(username)
                .map(AppUserDetails::new)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}

