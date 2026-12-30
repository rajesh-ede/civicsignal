package com.civicsignal.security;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    private static final String DUMMY_HASH = "$2a$10$dummyHashForUserDetailsTest000000000000000000000000";

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadsActiveUserByNormalizedEmailAndMapsAllConfirmedRoles() {
        for (UserRole role : UserRole.values()) {
            User user = new User("Role User", role.name().toLowerCase() + "@example.com", DUMMY_HASH, null, role);
            when(userRepository.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));

            UserDetails details = userDetailsService.loadUserByUsername("  " + user.getEmail().toUpperCase() + " ");

            assertEquals(user.getEmail(), details.getUsername());
            assertTrue(details.isEnabled());
            assertTrue(details.isAccountNonLocked());
            assertTrue(details.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name())));
        }
    }

    @Test
    void marksInactiveUserDisabledAndSuspendedUserLocked() {
        User inactive = new User("Inactive User", "inactive@example.com", DUMMY_HASH, null, UserRole.CITIZEN);
        inactive.deactivate();
        User suspended = new User("Suspended User", "suspended@example.com", DUMMY_HASH, null, UserRole.FIELD_WORKER);
        suspended.suspend();

        when(userRepository.findByEmailIgnoreCase("inactive@example.com")).thenReturn(Optional.of(inactive));
        when(userRepository.findByEmailIgnoreCase("suspended@example.com")).thenReturn(Optional.of(suspended));

        UserDetails inactiveDetails = userDetailsService.loadUserByUsername("inactive@example.com");
        assertFalse(inactiveDetails.isEnabled());
        assertTrue(inactiveDetails.isAccountNonLocked());

        UserDetails suspendedDetails = userDetailsService.loadUserByUsername("suspended@example.com");
        assertTrue(suspendedDetails.isEnabled());
        assertFalse(suspendedDetails.isAccountNonLocked());
    }

    @Test
    void throwsUsernameNotFoundWhenUserMissingOrBlank() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("missing@example.com"));
        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("   "));
    }
}
