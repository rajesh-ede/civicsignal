package com.civicsignal.department;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentMembershipServiceTest {

    private static final String ENCODED_HASH = "$2a$10$encodedHashValueForTestingOnly0000000000000000000000";

    @Mock
    private DepartmentMembershipRepository membershipRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private DepartmentMembershipService membershipService;

    @Test
    void rejectsMembershipForCitizenAndAdminAndInactiveDepartmentOrUser() {
        UUID citizenId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        UUID workerId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();
        Instant now = Instant.parse("2026-06-01T10:00:00Z");

        User citizen = persistedUser(citizenId, "c@example.com", UserRole.CITIZEN);
        User admin = persistedUser(adminId, "a@example.com", UserRole.ADMIN);
        User worker = persistedUser(workerId, "w@example.com", UserRole.FIELD_WORKER);
        Department activeDept = persistedDepartment(deptId, "Roads", "ROADS", true);

        when(userRepository.findById(citizenId)).thenReturn(Optional.of(citizen));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(workerId)).thenReturn(Optional.of(worker));
        when(departmentRepository.findById(deptId)).thenReturn(Optional.of(activeDept));

        assertThrows(BusinessRuleViolationException.class, () ->
                membershipService.assignMembership(citizenId, deptId, true, now));
        assertThrows(BusinessRuleViolationException.class, () ->
                membershipService.assignMembership(adminId, deptId, true, now));

        activeDept.deactivate();
        assertThrows(InvalidOperationException.class, () ->
                membershipService.assignMembership(workerId, deptId, true, now));

        activeDept.activate();
        worker.suspend();
        assertThrows(InvalidOperationException.class, () ->
                membershipService.assignMembership(workerId, deptId, true, now));
    }

    @Test
    void preventsDuplicateActiveAndDuplicatePrimaryMemberships() {
        UUID officerId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();
        Instant now = Instant.parse("2026-06-01T10:00:00Z");

        User officer = persistedUser(officerId, "o@example.com", UserRole.DEPARTMENT_OFFICER);
        Department dept = persistedDepartment(deptId, "Water Supply", "WATER", true);

        when(userRepository.findById(officerId)).thenReturn(Optional.of(officer));
        when(departmentRepository.findById(deptId)).thenReturn(Optional.of(dept));
        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(officerId, deptId)).thenReturn(true);

        assertThrows(ResourceAlreadyExistsException.class, () ->
                membershipService.assignMembership(officerId, deptId, false, now));

        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(officerId, deptId)).thenReturn(false);
        DepartmentMembership existingPrimary = DepartmentMembership.create(officer, dept, true, now);
        when(membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(officerId))
                .thenReturn(Optional.of(existingPrimary));

        assertThrows(ResourceAlreadyExistsException.class, () ->
                membershipService.assignMembership(officerId, deptId, true, now));
    }

    @Test
    void translatesConcurrentPartialUniqueIndexViolation() {
        UUID officerId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();
        Instant now = Instant.parse("2026-06-01T10:00:00Z");

        User officer = persistedUser(officerId, "o@example.com", UserRole.DEPARTMENT_OFFICER);
        Department dept = persistedDepartment(deptId, "Sanitation", "SANITATION", true);

        when(userRepository.findById(officerId)).thenReturn(Optional.of(officer));
        when(departmentRepository.findById(deptId)).thenReturn(Optional.of(dept));
        when(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(officerId, deptId)).thenReturn(false);
        when(membershipRepository.saveAndFlush(any(DepartmentMembership.class))).thenThrow(
                new DataIntegrityViolationException("duplicate key violates uk_dm_active_user_department")
        );

        ResourceAlreadyExistsException ex = assertThrows(ResourceAlreadyExistsException.class, () ->
                membershipService.assignMembership(officerId, deptId, false, now));
        assertTrue(ex.getMessage().contains("active membership"));
    }

    @Test
    void switchesPrimaryDepartmentByFlushingOldPrimaryFirst() {
        UUID officerId = UUID.randomUUID();
        UUID oldId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Instant now = Instant.parse("2026-06-01T10:00:00Z");

        User officer = persistedUser(officerId, "o@example.com", UserRole.DEPARTMENT_OFFICER);
        Department roads = persistedDepartment(UUID.randomUUID(), "Roads", "ROADS", true);
        Department drainage = persistedDepartment(UUID.randomUUID(), "Drainage", "DRAINAGE", true);

        DepartmentMembership oldPrimary = DepartmentMembership.create(officer, roads, true, now);
        ReflectionTestUtils.setField(oldPrimary, "id", oldId);
        DepartmentMembership target = DepartmentMembership.create(officer, drainage, false, now);
        ReflectionTestUtils.setField(target, "id", targetId);

        when(membershipRepository.findById(targetId)).thenReturn(Optional.of(target));
        when(membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(officerId))
                .thenReturn(Optional.of(oldPrimary));
        when(membershipRepository.saveAndFlush(target)).thenReturn(target);

        DepartmentMembership promoted = membershipService.setPrimaryDepartment(officerId, targetId);

        assertFalse(oldPrimary.isPrimary());
        assertTrue(promoted.isPrimary());

        InOrder order = inOrder(membershipRepository);
        order.verify(membershipRepository).flush();
        order.verify(membershipRepository).saveAndFlush(target);
    }

    @Test
    void validatesEndMembershipDatesAndPreventsDoubleEnding() {
        UUID officerId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();
        Instant joinedAt = Instant.parse("2026-06-01T10:00:00Z");
        Instant earlier = Instant.parse("2026-05-01T10:00:00Z");
        Instant endedAt = Instant.parse("2026-07-01T10:00:00Z");

        User officer = persistedUser(officerId, "o@example.com", UserRole.DEPARTMENT_OFFICER);
        Department roads = persistedDepartment(UUID.randomUUID(), "Roads", "ROADS", true);
        DepartmentMembership membership = DepartmentMembership.create(officer, roads, true, joinedAt);
        ReflectionTestUtils.setField(membership, "id", membershipId);

        when(membershipRepository.findById(membershipId)).thenReturn(Optional.of(membership));
        when(membershipRepository.saveAndFlush(membership)).thenReturn(membership);

        assertThrows(BusinessRuleViolationException.class, () ->
                membershipService.endMembership(membershipId, earlier));

        DepartmentMembership ended = membershipService.endMembership(membershipId, endedAt);
        assertFalse(ended.isActive());
        assertFalse(ended.isPrimary());
        assertEquals(endedAt, ended.getEndedAt());

        assertThrows(InvalidOperationException.class, () ->
                membershipService.endMembership(membershipId, endedAt.plusSeconds(60)));
        assertThrows(InvalidOperationException.class, () ->
                membershipService.setPrimaryDepartment(officerId, membershipId));
    }

    private static User persistedUser(UUID id, String email, UserRole role) {
        User user = new User("Test User", email, ENCODED_HASH, null, role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    private static Department persistedDepartment(UUID id, String name, String code, boolean active) {
        Department dept = new Department(name, code, null);
        ReflectionTestUtils.setField(dept, "id", id);
        if (!active) {
            dept.deactivate();
        }
        return dept;
    }
}
