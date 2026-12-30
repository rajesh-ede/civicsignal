package com.civicsignal.department;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service encapsulating lifecycle and historical integrity rules for
 * {@link DepartmentMembership}.
 *
 * <p>All state transitions delegate to {@link DepartmentMembership} domain methods.
 * Ended memberships are never deleted or reactivated; rejoining creates a new row.</p>
 */
@Service
@Transactional(readOnly = true)
public class DepartmentMembershipService {

    private final DepartmentMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    public DepartmentMembershipService(
            DepartmentMembershipRepository membershipRepository,
            UserRepository userRepository,
            DepartmentRepository departmentRepository
    ) {
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public DepartmentMembership assignMembership(
            UUID userId,
            UUID departmentId,
            boolean primary,
            Instant joinedAt
    ) {
        if (userId == null) {
            throw new BusinessRuleViolationException("User ID must not be null");
        }
        if (departmentId == null) {
            throw new BusinessRuleViolationException("Department ID must not be null");
        }
        if (joinedAt == null) {
            throw new BusinessRuleViolationException("joinedAt timestamp must not be null");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + departmentId));

        if (!user.getRole().isDepartmentStaff()) {
            throw new BusinessRuleViolationException(
                    "Only DEPARTMENT_OFFICER and FIELD_WORKER users can hold department memberships"
            );
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidOperationException(
                    "Cannot assign department membership to a non-active user account"
            );
        }
        if (!department.isActive()) {
            throw new InvalidOperationException(
                    "Cannot assign membership to an inactive department"
            );
        }
        if (membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(userId, departmentId)) {
            throw new ResourceAlreadyExistsException(
                    "User already has an active membership in this department"
            );
        }
        if (primary && membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(userId).isPresent()) {
            throw new ResourceAlreadyExistsException(
                    "User already has an active primary department membership"
            );
        }

        DepartmentMembership membership = DepartmentMembership.create(user, department, primary, joinedAt);
        try {
            return membershipRepository.saveAndFlush(membership);
        } catch (DataIntegrityViolationException ex) {
            throw translateConflict(ex, "Membership conflicts with an existing active or primary assignment");
        }
    }

    public DepartmentMembership findById(UUID membershipId) {
        if (membershipId == null) {
            throw new BusinessRuleViolationException("Membership ID must not be null");
        }
        return membershipRepository.findById(membershipId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department membership not found with id: " + membershipId
                ));
    }

    public List<DepartmentMembership> findActiveByUser(UUID userId) {
        requireUserExists(userId);
        return membershipRepository.findByUserIdAndActiveTrue(userId);
    }

    public List<DepartmentMembership> findActiveByDepartment(UUID departmentId) {
        requireDepartmentExists(departmentId);
        return membershipRepository.findByDepartmentIdAndActiveTrue(departmentId);
    }

    public Page<DepartmentMembership> findActiveByDepartment(UUID departmentId, Pageable pageable) {
        requireDepartmentExists(departmentId);
        return membershipRepository.findByDepartmentIdAndActiveTrue(departmentId, pageable);
    }

    public Page<DepartmentMembership> findActiveMemberships(Pageable pageable) {
        return membershipRepository.findByActiveTrue(pageable);
    }

    public Optional<DepartmentMembership> findActivePrimaryByUser(UUID userId) {
        requireUserExists(userId);
        return membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(userId);
    }

    public List<DepartmentMembership> findHistoryByUser(UUID userId) {
        requireUserExists(userId);
        return membershipRepository.findByUserIdOrderByJoinedAtDesc(userId);
    }

    public Page<DepartmentMembership> findHistoryByUser(UUID userId, Pageable pageable) {
        requireUserExists(userId);
        return membershipRepository.findByUserIdOrderByJoinedAtDesc(userId, pageable);
    }

    public List<DepartmentMembership> findHistoryByDepartment(UUID departmentId) {
        requireDepartmentExists(departmentId);
        return membershipRepository.findByDepartmentIdOrderByJoinedAtDesc(departmentId);
    }

    public Page<DepartmentMembership> findHistoryByDepartment(UUID departmentId, Pageable pageable) {
        requireDepartmentExists(departmentId);
        return membershipRepository.findByDepartmentIdOrderByJoinedAtDesc(departmentId, pageable);
    }

    /**
     * Atomically promotes an active membership to be the user's sole primary department.
     */
    @Transactional
    public DepartmentMembership setPrimaryDepartment(UUID userId, UUID targetMembershipId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("User ID must not be null");
        }
        DepartmentMembership target = findById(targetMembershipId);
        if (!target.getUser().getId().equals(userId)) {
            throw new BusinessRuleViolationException("Membership does not belong to the specified user");
        }
        if (!target.isActive()) {
            throw new InvalidOperationException("Cannot set an ended membership as primary");
        }
        if (target.isPrimary()) {
            return target;
        }

        Optional<DepartmentMembership> currentPrimaryOpt =
                membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(userId);
        if (currentPrimaryOpt.isPresent()) {
            DepartmentMembership currentPrimary = currentPrimaryOpt.get();
            currentPrimary.clearPrimary();
            // Flush before promoting target so PostgreSQL removes the old row from uk_dm_active_user_primary.
            membershipRepository.flush();
        }

        target.markPrimary();
        try {
            return membershipRepository.saveAndFlush(target);
        } catch (DataIntegrityViolationException ex) {
            throw translateConflict(ex, "Another primary department membership was set concurrently");
        }
    }

    /**
     * Permanently ends an active membership while keeping its historical record intact.
     */
    @Transactional
    public DepartmentMembership endMembership(UUID membershipId, Instant endedAt) {
        if (endedAt == null) {
            throw new BusinessRuleViolationException("endedAt timestamp must not be null");
        }

        DepartmentMembership membership = findById(membershipId);
        if (!membership.isActive()) {
            throw new InvalidOperationException("Department membership is already ended");
        }
        if (endedAt.isBefore(membership.getJoinedAt())) {
            throw new BusinessRuleViolationException("endedAt cannot be earlier than joinedAt");
        }

        membership.end(endedAt);
        return membershipRepository.saveAndFlush(membership);
    }

    private void requireUserExists(UUID userId) {
        if (userId == null) {
            throw new BusinessRuleViolationException("User ID must not be null");
        }
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }
    }

    private void requireDepartmentExists(UUID departmentId) {
        if (departmentId == null) {
            throw new BusinessRuleViolationException("Department ID must not be null");
        }
        if (!departmentRepository.existsById(departmentId)) {
            throw new ResourceNotFoundException("Department not found with id: " + departmentId);
        }
    }

    private static ResourceAlreadyExistsException translateConflict(
            DataIntegrityViolationException ex,
            String fallbackMessage
    ) {
        String causeMessage = ex.getMostSpecificCause() != null
                ? ex.getMostSpecificCause().getMessage()
                : "";
        if (causeMessage.contains("uk_dm_active_user_department")) {
            return new ResourceAlreadyExistsException(
                    "User already has an active membership in this department",
                    ex
            );
        }
        if (causeMessage.contains("uk_dm_active_user_primary")) {
            return new ResourceAlreadyExistsException(
                    "User already has an active primary department membership",
                    ex
            );
        }
        return new ResourceAlreadyExistsException(fallbackMessage, ex);
    }
}
