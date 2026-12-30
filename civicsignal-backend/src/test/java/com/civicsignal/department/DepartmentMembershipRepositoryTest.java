
package com.civicsignal.department;

import com.civicsignal.common.enums.UserRole;
import com.civicsignal.user.User;
import com.civicsignal.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DepartmentMembershipRepositoryTest {

    private static final String DUMMY_HASH =
            "$2a$10$dummyHashForRepositoryTestingOnly000000000000000000";

    @Autowired
    private DepartmentMembershipRepository membershipRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private String uniqueSuffix() {
        return UUID.randomUUID().toString()
                .substring(0, 8).toLowerCase();
    }

    private User createUser(String name, UserRole role) {
        return userRepository.saveAndFlush(new User(
                name,
                name.toLowerCase().replace(" ", ".") + "." +
                        uniqueSuffix() + "@example.com",
                DUMMY_HASH,
                null,
                role
        ));
    }

    private Department createDepartment(String name, String prefix) {
        String suffix = uniqueSuffix();

        return departmentRepository.saveAndFlush(
                new Department(
                        name + " " + suffix,
                        prefix + "_" + suffix.toUpperCase(),
                        null
                )
        );
    }

    @Test
    void preservesHistoryWhenEndingAndRejoiningSameDepartment() {
        User officer = createUser("Ravi Officer", UserRole.DEPARTMENT_OFFICER);

        Department roads = createDepartment("Roads Infrastructure", "ROAD");
        Department drainage = createDepartment("Drainage Sewage", "DRAIN");

        Instant t1 = Instant.parse("2026-01-10T08:00:00Z");
        Instant t2 = Instant.parse("2026-03-01T08:00:00Z");
        Instant t3 = Instant.parse("2026-06-01T08:00:00Z");

        DepartmentMembership firstRoads =
                DepartmentMembership.create(officer, roads, true, t1);

        membershipRepository.saveAndFlush(firstRoads);

        assertTrue(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                officer.getId(), roads.getId()));

        assertTrue(membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(
                officer.getId()).isPresent());

        firstRoads.end(t2);
        membershipRepository.flush();

        assertFalse(membershipRepository.existsByUserIdAndDepartmentIdAndActiveTrue(
                officer.getId(), roads.getId()));

        assertTrue(membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(
                officer.getId()).isEmpty());

        DepartmentMembership secondRoads =
                DepartmentMembership.create(officer, roads, false, t3);

        DepartmentMembership drainagePrimary =
                DepartmentMembership.create(officer, drainage, true, t3);

        membershipRepository.saveAllAndFlush(
                List.of(secondRoads, drainagePrimary));

        entityManager.clear();

        List<DepartmentMembership> activeForUser =
                membershipRepository.findByUserIdAndActiveTrue(officer.getId());

        assertEquals(2, activeForUser.size());

        List<DepartmentMembership> activeForRoads =
                membershipRepository.findByDepartmentIdAndActiveTrue(roads.getId());

        assertEquals(1, activeForRoads.size());
        assertEquals(secondRoads.getId(), activeForRoads.get(0).getId());

        var primary = membershipRepository.findByUserIdAndActiveTrueAndPrimaryTrue(
                officer.getId());

        assertTrue(primary.isPresent());
        assertEquals(drainagePrimary.getId(), primary.get().getId());

        List<DepartmentMembership> userHistory =
                membershipRepository.findByUserIdOrderByJoinedAtDesc(officer.getId());

        assertEquals(3, userHistory.size());
        assertEquals(t3, userHistory.get(0).getJoinedAt());
        assertEquals(t1, userHistory.get(2).getJoinedAt());
        assertFalse(userHistory.get(2).isActive());
        assertEquals(t2, userHistory.get(2).getEndedAt());

        List<DepartmentMembership> roadsHistory =
                membershipRepository.findByDepartmentIdOrderByJoinedAtDesc(roads.getId());

        assertEquals(2, roadsHistory.size());
        assertTrue(roadsHistory.get(0).isActive());
        assertFalse(roadsHistory.get(1).isActive());
    }

    @Test
    void enforcesSingleActivePrimaryAndSingleActiveUserDepartmentAtDatabaseLevel() {
        User worker = createUser("Meera Worker", UserRole.FIELD_WORKER);

        Department roads = createDepartment("Roads Infrastructure", "ROAD");
        Department water = createDepartment("Water Supply", "WATER");

        Instant now = Instant.parse("2026-04-01T08:00:00Z");

        membershipRepository.saveAndFlush(
                DepartmentMembership.create(worker, roads, true, now));

        DepartmentMembership duplicatePrimary =
                DepartmentMembership.create(worker, water, true, now);

        assertThrows(DataIntegrityViolationException.class,
                () -> membershipRepository.saveAndFlush(duplicatePrimary));
    }

    @Test
    void enforcesSingleActiveMembershipPerUserAndDepartment() {
        User worker = createUser("Kiran Worker", UserRole.FIELD_WORKER);

        Department sanitation = createDepartment("Sanitation", "SAN");

        Instant now = Instant.parse("2026-04-01T08:00:00Z");

        membershipRepository.saveAndFlush(
                DepartmentMembership.create(worker, sanitation, true, now));

        DepartmentMembership duplicateActive =
                DepartmentMembership.create(worker, sanitation, false, now);

        assertThrows(DataIntegrityViolationException.class,
                () -> membershipRepository.saveAndFlush(duplicateActive));
    }

    @Test
    void paginatesActiveAndHistoricalMemberships() {
        User workerOne = createUser("Worker One", UserRole.FIELD_WORKER);
        User workerTwo = createUser("Worker Two", UserRole.FIELD_WORKER);

        Department electricity =
                createDepartment("Electricity Streetlights", "ELEC");

        Instant t1 = Instant.parse("2026-02-01T08:00:00Z");
        Instant t2 = Instant.parse("2026-03-01T08:00:00Z");
        Instant t3 = Instant.parse("2026-04-01T08:00:00Z");

        DepartmentMembership ended =
                DepartmentMembership.create(workerOne, electricity, true, t1);

        membershipRepository.saveAndFlush(ended);
        ended.end(t2);
        membershipRepository.flush();

        DepartmentMembership activeOne =
                DepartmentMembership.create(workerOne, electricity, true, t3);

        DepartmentMembership activeTwo =
                DepartmentMembership.create(workerTwo, electricity, true, t3);

        membershipRepository.saveAllAndFlush(
                List.of(activeOne, activeTwo));

        entityManager.clear();

        Page<DepartmentMembership> activePage =
                membershipRepository.findByUserIdInAndActiveTrue(
                        List.of(workerOne.getId(), workerTwo.getId()),
                        PageRequest.of(0, 1));

        assertEquals(2, activePage.getTotalElements());
        assertEquals(2, activePage.getTotalPages());
        assertEquals(1, activePage.getContent().size());

        Page<DepartmentMembership> deptActivePage =
                membershipRepository.findByDepartmentIdAndActiveTrue(
                        electricity.getId(), PageRequest.of(0, 1));

        assertEquals(2, deptActivePage.getTotalElements());

        Page<DepartmentMembership> userHistoryPage =
                membershipRepository.findByUserIdOrderByJoinedAtDesc(
                        workerOne.getId(), PageRequest.of(0, 1));

        assertEquals(2, userHistoryPage.getTotalElements());
        assertEquals(t3, userHistoryPage.getContent().get(0).getJoinedAt());

        Page<DepartmentMembership> deptHistoryPage =
                membershipRepository.findByDepartmentIdOrderByJoinedAtDesc(
                        electricity.getId(), PageRequest.of(0, 2));

        assertEquals(3, deptHistoryPage.getTotalElements());
        assertEquals(2, deptHistoryPage.getContent().size());
    }
}
