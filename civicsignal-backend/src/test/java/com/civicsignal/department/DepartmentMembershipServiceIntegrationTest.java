package com.civicsignal.department;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import com.civicsignal.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies real PostgreSQL behavior for service-layer transactions, partial unique indexes,
 * primary membership switching, history preservation, and rollback safety.
 */
@SpringBootTest
class DepartmentMembershipServiceIntegrationTest {

    private static final String ENCODED_HASH = "$2a$10$encodedHashValueForTestingOnly0000000000000000000000";

    @Autowired
    private UserService userService;

    @Autowired
    private DepartmentService departmentService;

    @Autowired
    private DepartmentMembershipService membershipService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DepartmentMembershipRepository membershipRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void switchesPrimaryDepartmentPreservesHistoryAndPreventsRoleChangeWhileActive() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User officer = null;
        Department roads = null;
        Department water = null;

        try {
            officer = userService.registerUser(
                    "Integration Officer",
                    "officer." + suffix + "@example.com",
                    ENCODED_HASH,
                    null,
                    UserRole.DEPARTMENT_OFFICER
            );
            roads = departmentService.createDepartment("Roads " + suffix, "ROADS_" + suffix, null);
            water = departmentService.createDepartment("Water " + suffix, "WATER_" + suffix, null);

            Instant t1 = Instant.parse("2026-01-15T09:00:00Z");
            Instant t2 = Instant.parse("2026-02-15T09:00:00Z");
            Instant t3 = Instant.parse("2026-03-15T09:00:00Z");

            DepartmentMembership roadsM = membershipService.assignMembership(
                    officer.getId(), roads.getId(), true, t1
            );
            DepartmentMembership waterM = membershipService.assignMembership(
                    officer.getId(), water.getId(), false, t1
            );

            UUID officerId = officer.getId();
            UUID roadsId = roads.getId();
            assertThrows(ResourceAlreadyExistsException.class, () ->
                    membershipService.assignMembership(officerId, roadsId, false, t2));

            // Atomic primary swap across PostgreSQL partial unique index uk_dm_active_user_primary.
            DepartmentMembership promoted = membershipService.setPrimaryDepartment(officerId, waterM.getId());
            assertTrue(promoted.isPrimary());
            assertFalse(membershipService.findById(roadsM.getId()).isPrimary());

            // Role change to non-staff must fail while active memberships remain.
            assertThrows(InvalidOperationException.class, () ->
                    userService.changeRole(officerId, UserRole.CITIZEN));

            // End roads membership, rejoin as new historical row, verify history preserved.
            DepartmentMembership ended = membershipService.endMembership(roadsM.getId(), t2);
            assertFalse(ended.isActive());
            assertEquals(t2, ended.getEndedAt());

            DepartmentMembership rejoined = membershipService.assignMembership(
                    officerId, roadsId, false, t3
            );
            assertTrue(rejoined.isActive());

            List<DepartmentMembership> history = membershipService.findHistoryByUser(officerId);
            assertEquals(3, history.size());
            assertEquals(rejoined.getId(), history.get(0).getId());
        } finally {
            cleanup(officer, roads, water);
        }
    }

    @Test
    void rollsBackEntireTransactionWhenSubsequentOperationFails() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User officer = null;
        Department roads = null;
        Department water = null;

        try {
            officer = userService.registerUser(
                    "Rollback Officer",
                    "rollback." + suffix + "@example.com",
                    ENCODED_HASH,
                    null,
                    UserRole.DEPARTMENT_OFFICER
            );
            roads = departmentService.createDepartment("RB Roads " + suffix, "RBR_" + suffix, null);
            water = departmentService.createDepartment("RB Water " + suffix, "RBW_" + suffix, null);

            Instant t1 = Instant.parse("2026-04-01T09:00:00Z");
            Instant t2 = Instant.parse("2026-05-01T09:00:00Z");

            DepartmentMembership roadsM = membershipService.assignMembership(
                    officer.getId(), roads.getId(), true, t1
            );
            UUID officerId = officer.getId();
            UUID waterId = water.getId();
            UUID roadsMembershipId = roadsM.getId();

            assertThrows(InvalidOperationException.class, () ->
                    transactionTemplate.executeWithoutResult(status -> {
                        // First mutation succeeds inside the transaction.
                        membershipService.assignMembership(officerId, waterId, false, t2);
                        // Second mutation violates rule (cannot demote with active memberships) -> rollback.
                        userService.changeRole(officerId, UserRole.CITIZEN);
                    })
            );

            // Verify first mutation was rolled back cleanly in PostgreSQL.
            assertEquals(1, membershipService.findActiveByUser(officerId).size());
            assertEquals(roadsMembershipId, membershipService.findActiveByUser(officerId).get(0).getId());
            assertEquals(UserRole.DEPARTMENT_OFFICER, userService.findById(officerId).getRole());
        } finally {
            cleanup(officer, roads, water);
        }
    }

    private void cleanup(User user, Department... departments) {
        if (user != null) {
            List<DepartmentMembership> rows = membershipRepository.findByUserIdOrderByJoinedAtDesc(user.getId());
            membershipRepository.deleteAllInBatch(rows);
            userRepository.deleteById(user.getId());
        }
        for (Department dept : departments) {
            if (dept != null) {
                departmentRepository.deleteById(dept.getId());
            }
        }
    }
}
