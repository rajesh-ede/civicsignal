package com.civicsignal.user;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.Department;
import com.civicsignal.department.DepartmentMembership;
import com.civicsignal.department.DepartmentMembershipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String ENCODED_HASH = "$2a$10$encodedHashValueForTestingOnly0000000000000000000000";

    @Mock
    private UserRepository userRepository;

    @Mock
    private DepartmentMembershipRepository membershipRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void registersUserWithNormalizedEmail() {
        when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = userService.registerUser(
                "  Asha Rao  ",
                "  ASHA@Example.COM ",
                ENCODED_HASH,
                " +919876543210 ",
                UserRole.CITIZEN
        );

        assertEquals("Asha Rao", created.getFullName());
        assertEquals("asha@example.com", created.getEmail());
        assertEquals("+919876543210", created.getPhoneNumber());
        assertEquals(UserRole.CITIZEN, created.getRole());
        assertEquals(AccountStatus.ACTIVE, created.getStatus());
        verify(userRepository).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsDuplicateEmailRegistration() {
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThrows(ResourceAlreadyExistsException.class, () ->
                userService.registerUser("Dup User", "DUP@example.com", ENCODED_HASH, null, UserRole.CITIZEN)
        );
    }

    @Test
    void translatesConcurrentUniqueViolationOnRegister() {
        when(userRepository.existsByEmailIgnoreCase("race@example.com")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("uk_users_email_lower"));

        assertThrows(ResourceAlreadyExistsException.class, () ->
                userService.registerUser("Race User", "race@example.com", ENCODED_HASH, null, UserRole.CITIZEN)
        );
    }

    @Test
    void validatesRequiredRegistrationFields() {
        assertThrows(BusinessRuleViolationException.class, () ->
                userService.registerUser(" ", "a@example.com", ENCODED_HASH, null, UserRole.CITIZEN));
        assertThrows(BusinessRuleViolationException.class, () ->
                userService.registerUser("Valid Name", "not-an-email", ENCODED_HASH, null, UserRole.CITIZEN));
        assertThrows(BusinessRuleViolationException.class, () ->
                userService.registerUser("Valid Name", "a@example.com", " ", null, UserRole.CITIZEN));
        assertThrows(BusinessRuleViolationException.class, () ->
                userService.registerUser("Valid Name", "a@example.com", ENCODED_HASH, "abc", UserRole.CITIZEN));
        assertThrows(BusinessRuleViolationException.class, () ->
                userService.registerUser("Valid Name", "a@example.com", ENCODED_HASH, null, null));
    }

    @Test
    void findsUserByIdAndEmailAndSupportsPagination() {
        UUID id = UUID.randomUUID();
        User user = persistedUser(id, "citizen@example.com", UserRole.CITIZEN);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("citizen@example.com")).thenReturn(Optional.of(user));
        when(userRepository.findAll(PageRequest.of(0, 5))).thenReturn(new PageImpl<>(List.of(user)));

        assertEquals(user, userService.findById(id));
        assertEquals(user, userService.findByEmail(" CITIZEN@Example.com "));
        Page<User> page = userService.findAll(PageRequest.of(0, 5));
        assertEquals(1, page.getTotalElements());
    }

    @Test
    void throwsNotFoundForMissingUser() {
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.findById(id));
    }

    @Test
    void updatesProfileAndRejectsInactiveUserUpdate() {
        UUID id = UUID.randomUUID();
        User user = persistedUser(id, "old@example.com", UserRole.CITIZEN);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("new@example.com")).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        User updated = userService.updateProfile(id, "New Name", "NEW@example.com", "+911234567890");
        assertEquals("New Name", updated.getFullName());
        assertEquals("new@example.com", updated.getEmail());

        user.deactivate();
        assertThrows(InvalidOperationException.class, () ->
                userService.updateProfile(id, "Other Name", "other@example.com", null));
    }

    @Test
    void preventsChangingStaffRoleToNonStaffWhileActiveMembershipsExist() {
        UUID userId = UUID.randomUUID();
        User officer = persistedUser(userId, "officer@example.com", UserRole.DEPARTMENT_OFFICER);
        Department roads = new Department("Roads and Infrastructure", "ROADS", null);
        DepartmentMembership active = DepartmentMembership.create(officer, roads, true, Instant.now());

        when(userRepository.findById(userId)).thenReturn(Optional.of(officer));
        when(membershipRepository.findByUserIdAndActiveTrue(userId)).thenReturn(List.of(active));

        assertThrows(InvalidOperationException.class, () -> userService.changeRole(userId, UserRole.CITIZEN));
        assertThrows(InvalidOperationException.class, () -> userService.changeRole(userId, UserRole.ADMIN));
    }

    @Test
    void allowsChangingStaffRoleBetweenStaffRolesAndToNonStaffWhenCleared() {
        UUID userId = UUID.randomUUID();
        User officer = persistedUser(userId, "officer@example.com", UserRole.DEPARTMENT_OFFICER);

        when(userRepository.findById(userId)).thenReturn(Optional.of(officer));
        when(userRepository.saveAndFlush(officer)).thenReturn(officer);

        User promoted = userService.changeRole(userId, UserRole.FIELD_WORKER);
        assertEquals(UserRole.FIELD_WORKER, promoted.getRole());

        when(membershipRepository.findByUserIdAndActiveTrue(userId)).thenReturn(List.of());
        User demoted = userService.changeRole(userId, UserRole.CITIZEN);
        assertEquals(UserRole.CITIZEN, demoted.getRole());

        assertThrows(InvalidOperationException.class, () -> userService.changeRole(userId, UserRole.CITIZEN));
    }

    @Test
    void enforcesAccountStatusTransitions() {
        UUID userId = UUID.randomUUID();
        User user = persistedUser(userId, "status@example.com", UserRole.CITIZEN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.saveAndFlush(user)).thenReturn(user);

        assertThrows(InvalidOperationException.class, () -> userService.activateUser(userId));

        assertEquals(AccountStatus.SUSPENDED, userService.suspendUser(userId).getStatus());
        assertThrows(InvalidOperationException.class, () -> userService.suspendUser(userId));

        assertEquals(AccountStatus.ACTIVE, userService.activateUser(userId).getStatus());
        assertEquals(AccountStatus.INACTIVE, userService.deactivateUser(userId).getStatus());
        assertThrows(InvalidOperationException.class, () -> userService.deactivateUser(userId));
        assertThrows(InvalidOperationException.class, () -> userService.suspendUser(userId));

        assertEquals(AccountStatus.ACTIVE, userService.activateUser(userId).getStatus());
    }

    private static User persistedUser(UUID id, String email, UserRole role) {
        User user = new User("Test User", email, ENCODED_HASH, null, role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
