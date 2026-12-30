package com.civicsignal.security;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Loads CIVICSIGNAL accounts by normalized email for Spring Security authentication.
 * Maps the exact four {@code UserRole} values to {@code ROLE_*} authorities and
 * reflects {@code AccountStatus} in Spring Security's account flags.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        if (email == null || email.trim().isEmpty()) {
            throw new UsernameNotFoundException("User not found");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        boolean suspended = user.getStatus() == AccountStatus.SUSPENDED;
        boolean inactive = user.getStatus() == AccountStatus.INACTIVE;

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                .disabled(inactive)
                .accountLocked(suspended)
                .accountExpired(false)
                .credentialsExpired(false)
                .build();
    }
}
