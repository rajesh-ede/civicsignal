package com.civicsignal.user;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.DepartmentMembershipRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Application service encapsulating business rules for {@link User} lifecycle management.
 *
 * <p><strong>Password boundary:</strong> Authentication and password encoding are not yet
 * implemented in Phase 4. {@link #registerUser(String, String, String, String, UserRole)}
 * intentionally accepts only a pre-encoded {@code passwordHash}; callers must never pass
 * plaintext passwords.</p>
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{7,15}$");
    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 120;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final int MAX_PASSWORD_HASH_LENGTH = 255;
    private static final int MAX_PHONE_LENGTH = 20;

    private final UserRepository userRepository;
    private final DepartmentMembershipRepository membershipRepository;

    public UserService(
            UserRepository userRepository,
            DepartmentMembershipRepository membershipRepository
    ) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
    }

    /**
     * Registers a new user using an already encoded password hash.
     */
    @Transactional
    public User registerUser(
            String fullName,
            String email,
            String encodedPasswordHash,
            String phoneNumber,
            UserRole role
    ) {
        String normalizedName = validateFullName(fullName);
        String normalizedEmail = normalizeAndValidateEmail(email);
        String validHash = validatePasswordHash(encodedPasswordHash);
        String normalizedPhone = normalizeAndValidatePhone(phoneNumber);
        if (role == null) {
            throw new BusinessRuleViolationException("User role must not be null");
        }

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ResourceAlreadyExistsException("A user with this email already exists");
        }

        User user = new User(normalizedName, normalizedEmail, validHash, normalizedPhone, role);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException("A user with this email already exists", ex);
        }
    }

    public User findById(UUID userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("User ID must not be null");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }

    public User findByEmail(String email) {
        String normalizedEmail = normalizeAndValidateEmail(email);
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + normalizedEmail));
    }

    public Page<User> findAll(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public List<User> findByRole(UserRole role) {
        if (role == null) {
            throw new BusinessRuleViolationException("User role must not be null");
        }
        return userRepository.findByRole(role);
    }

    public Page<User> findByRole(UserRole role, Pageable pageable) {
        if (role == null) {
            throw new BusinessRuleViolationException("User role must not be null");
        }
        return userRepository.findByRole(role, pageable);
    }

    public List<User> findByStatus(AccountStatus status) {
        if (status == null) {
            throw new BusinessRuleViolationException("Account status must not be null");
        }
        return userRepository.findByStatus(status);
    }

    public Page<User> findByStatus(AccountStatus status, Pageable pageable) {
        if (status == null) {
            throw new BusinessRuleViolationException("Account status must not be null");
        }
        return userRepository.findByStatus(status, pageable);
    }

    public Page<User> findByRoleAndStatus(UserRole role, AccountStatus status, Pageable pageable) {
        if (role == null) {
            throw new BusinessRuleViolationException("User role must not be null");
        }
        if (status == null) {
            throw new BusinessRuleViolationException("Account status must not be null");
        }
        return userRepository.findByRoleAndStatus(role, status, pageable);
    }

    @Transactional
    public User updateProfile(UUID userId, String fullName, String email, String phoneNumber) {
        User user = findById(userId);
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new InvalidOperationException("Cannot update profile of an inactive user account");
        }

        String normalizedName = validateFullName(fullName);
        String normalizedEmail = normalizeAndValidateEmail(email);
        String normalizedPhone = normalizeAndValidatePhone(phoneNumber);

        userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new ResourceAlreadyExistsException("A user with this email already exists");
                });

        user.updateFullName(normalizedName);
        user.updateEmail(normalizedEmail);
        user.updatePhoneNumber(normalizedPhone);

        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException("A user with this email already exists", ex);
        }
    }

    @Transactional
    public User changeRole(UUID userId, UserRole newRole) {
        if (newRole == null) {
            throw new BusinessRuleViolationException("New role must not be null");
        }

        User user = findById(userId);
        if (user.getRole() == newRole) {
            throw new InvalidOperationException("User already has role: " + newRole);
        }

        if (!newRole.isDepartmentStaff() && !membershipRepository.findByUserIdAndActiveTrue(userId).isEmpty()) {
            throw new InvalidOperationException(
                    "Cannot change role to " + newRole + " while the user has active department memberships"
            );
        }

        user.changeRole(newRole);
        return userRepository.saveAndFlush(user);
    }

    @Transactional
    public User activateUser(UUID userId) {
        User user = findById(userId);
        if (user.getStatus() == AccountStatus.ACTIVE) {
            throw new InvalidOperationException("User account is already active");
        }
        user.activate();
        return userRepository.saveAndFlush(user);
    }

    @Transactional
    public User deactivateUser(UUID userId) {
        User user = findById(userId);
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new InvalidOperationException("User account is already inactive");
        }
        user.deactivate();
        return userRepository.saveAndFlush(user);
    }

    @Transactional
    public User suspendUser(UUID userId) {
        User user = findById(userId);
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new InvalidOperationException("User account is already suspended");
        }
        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new InvalidOperationException("Cannot suspend an inactive user account; activate it first");
        }
        user.suspend();
        return userRepository.saveAndFlush(user);
    }

    private static String validateFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Full name must not be blank");
        }
        String trimmed = fullName.trim();
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleViolationException(
                    "Full name must be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH + " characters"
            );
        }
        return trimmed;
    }

    private static String normalizeAndValidateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Email must not be blank");
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BusinessRuleViolationException("Email format is invalid");
        }
        return normalized;
    }

    private static String validatePasswordHash(String encodedPasswordHash) {
        if (encodedPasswordHash == null || encodedPasswordHash.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Encoded password hash must not be blank");
        }
        String trimmed = encodedPasswordHash.trim();
        if (trimmed.length() > MAX_PASSWORD_HASH_LENGTH) {
            throw new BusinessRuleViolationException(
                    "Encoded password hash must not exceed " + MAX_PASSWORD_HASH_LENGTH + " characters"
            );
        }
        return trimmed;
    }

    private static String normalizeAndValidatePhone(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            return null;
        }
        String trimmed = phoneNumber.trim();
        if (trimmed.length() > MAX_PHONE_LENGTH || !PHONE_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessRuleViolationException(
                    "Phone number must contain 7 to 15 digits with an optional leading '+'"
            );
        }
        return trimmed;
    }
}
