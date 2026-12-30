package com.civicsignal.user;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    private static final String DUMMY_HASH = "$2a$10$dummyHashForRepositoryTestingOnly000000000000000000";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void findsAndDetectsEmailCaseInsensitively() {
        User user = new User(
                "Asha Citizen",
                "Asha.Citizen@Example.COM",
                DUMMY_HASH,
                "+919876543210",
                UserRole.CITIZEN
        );
        userRepository.saveAndFlush(user);
        entityManager.clear();

        Optional<User> found = userRepository.findByEmailIgnoreCase("ASHA.CITIZEN@example.com");
        assertTrue(found.isPresent());
        assertEquals("asha.citizen@example.com", found.get().getEmail());

        assertTrue(userRepository.existsByEmailIgnoreCase("asha.citizen@EXAMPLE.COM"));
        assertFalse(userRepository.existsByEmailIgnoreCase("missing@example.com"));
    }

    @Test
    void enforcesUniqueEmailConstraintRegardlessOfCase() {
        userRepository.saveAndFlush(new User(
                "First User",
                "duplicate@example.com",
                DUMMY_HASH,
                null,
                UserRole.CITIZEN
        ));

        User duplicate = new User(
                "Second User",
                "DUPLICATE@Example.com",
                DUMMY_HASH,
                null,
                UserRole.ADMIN
        );

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(duplicate));
    }

    @Test
    void filtersByRoleStatusAndActiveUsersWithPagination() {
        User citizenActive = new User("Citizen One", "c1@example.com", DUMMY_HASH, null, UserRole.CITIZEN);
        User officerActive = new User("Officer One", "o1@example.com", DUMMY_HASH, null, UserRole.DEPARTMENT_OFFICER);
        User officerInactive = new User("Officer Two", "o2@example.com", DUMMY_HASH, null, UserRole.DEPARTMENT_OFFICER);
        officerInactive.deactivate();
        User workerSuspended = new User("Worker One", "w1@example.com", DUMMY_HASH, null, UserRole.FIELD_WORKER);
        workerSuspended.suspend();

        userRepository.saveAllAndFlush(List.of(citizenActive, officerActive, officerInactive, workerSuspended));
        entityManager.clear();

        List<UUID> fixtureIds = List.of(
                citizenActive.getId(), officerActive.getId(), officerInactive.getId(), workerSuspended.getId());
        assertEquals(2, userRepository.findByIdInAndRole(fixtureIds, UserRole.DEPARTMENT_OFFICER).size());
        assertEquals(2, userRepository.findByIdInAndStatus(fixtureIds, AccountStatus.ACTIVE).size());
        assertEquals(1, userRepository.findByIdInAndStatus(fixtureIds, AccountStatus.INACTIVE).size());
        assertEquals(1, userRepository.findByIdInAndStatus(fixtureIds, AccountStatus.SUSPENDED).size());
        assertEquals(1, userRepository.findByIdInAndRoleAndStatus(
                fixtureIds, UserRole.DEPARTMENT_OFFICER, AccountStatus.ACTIVE).size());

        Page<User> activePage = userRepository.findByIdInAndStatus(
                fixtureIds, AccountStatus.ACTIVE, PageRequest.of(0, 1, Sort.by("email").ascending()));
        assertEquals(2, activePage.getTotalElements());
        assertEquals(2, activePage.getTotalPages());
        assertEquals(1, activePage.getContent().size());
        assertEquals("c1@example.com", activePage.getContent().get(0).getEmail());

        Page<User> officerPage = userRepository.findByIdInAndRole(
                fixtureIds, UserRole.DEPARTMENT_OFFICER, PageRequest.of(0, 1));
        assertEquals(2, officerPage.getTotalElements());
        assertEquals(1, officerPage.getContent().size());

        Page<User> roleStatusPage = userRepository.findByIdInAndRoleAndStatus(
                fixtureIds,
                UserRole.DEPARTMENT_OFFICER,
                AccountStatus.ACTIVE,
                PageRequest.of(0, 5)
        );
        assertEquals(1, roleStatusPage.getTotalElements());
    }
}
