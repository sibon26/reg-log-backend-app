package com.auth.backend.security;

import com.auth.backend.entity.User;
import com.auth.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Loads a user by email OR mobile number and assigns their role authority.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        // Detect whether the identifier looks like a mobile number (digits only)
        User user;
        if (identifier != null && identifier.matches("^[0-9]{10}$")) {
            user = userRepository.findByMobileNumber(identifier)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        } else {
            user = userRepository.findByEmail(identifier)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        }

        String role = (user.getRole() != null && !user.getRole().isEmpty()) ? user.getRole() : "ROLE_USER";

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),   // principal is always the email
                user.getPassword(),
                user.isEnabled(),
                true,
                true,
                true,
                Collections.singletonList(new SimpleGrantedAuthority(role))
        );
    }
}
