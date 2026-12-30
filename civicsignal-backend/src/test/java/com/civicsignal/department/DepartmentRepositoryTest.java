
package com.civicsignal.department;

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
class DepartmentRepositoryTest {

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private TestEntityManager entityManager;

    private String uniqueSuffix() {
        return UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();
    }

    @Test
    void findsAndChecksDepartmentCodeAndNameCaseInsensitively() {
        String suffix = uniqueSuffix();
        String code = "ROAD_" + suffix;
        String name = "Roads Infrastructure " + suffix;

        Department roads = new Department(name, code, "Road repairs");
        departmentRepository.saveAndFlush(roads);
        entityManager.clear();

        Optional<Department> byCode =
                departmentRepository.findByCodeIgnoreCase(code.toLowerCase());

        assertTrue(byCode.isPresent());
        assertEquals(code, byCode.get().getCode());

        Optional<Department> byName =
                departmentRepository.findByNameIgnoreCase(name.toLowerCase());

        assertTrue(byName.isPresent());
        assertEquals(name, byName.get().getName());

        assertTrue(departmentRepository.existsByCodeIgnoreCase(code.toLowerCase()));
        assertTrue(departmentRepository.existsByNameIgnoreCase(name.toUpperCase()));
        assertFalse(departmentRepository.existsByCodeIgnoreCase("UNKNOWN"));
        assertFalse(departmentRepository.existsByNameIgnoreCase("Unknown Department"));
    }

    @Test
    void enforcesUniqueDepartmentNameCaseInsensitively() {
        String suffix = uniqueSuffix();
        String name = "Water Supply " + suffix;

        departmentRepository.saveAndFlush(
                new Department(name, "WAT_" + suffix, "Water services")
        );

        Department duplicate = new Department(
                name.toLowerCase(),
                "WAT_ALT_" + suffix,
                "Duplicate name"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> departmentRepository.saveAndFlush(duplicate)
        );
    }

    @Test
    void enforcesUniqueDepartmentCodeCaseInsensitively() {
        String suffix = uniqueSuffix();
        String code = "SAN_" + suffix;

        departmentRepository.saveAndFlush(
                new Department("Sanitation " + suffix, code, "Waste management")
        );

        Department duplicate = new Department(
                "Sanitation Services " + suffix,
                code.toLowerCase(),
                "Duplicate code"
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> departmentRepository.saveAndFlush(duplicate)
        );
    }

    @Test
    void queriesActiveAndInactiveDepartmentsWithPagination() {
        String suffix = uniqueSuffix();

        Department roads = new Department(
                "Roads " + suffix, "ROAD_" + suffix, null
        );

        Department water = new Department(
                "Water " + suffix, "WATER_" + suffix, null
        );

        Department legacy = new Department(
                "Legacy " + suffix, "LEGACY_" + suffix, null
        );

        legacy.deactivate();

        departmentRepository.saveAllAndFlush(
                List.of(roads, water, legacy)
        );

        entityManager.clear();

        List<UUID> fixtureIds =
                List.of(roads.getId(), water.getId(), legacy.getId());

        assertEquals(2,
                departmentRepository.findByIdInAndActiveTrue(fixtureIds).size());

        assertEquals(1,
                departmentRepository.findByIdInAndActiveFalse(fixtureIds).size());

        Page<Department> activePage =
                departmentRepository.findByIdInAndActiveTrue(
                        fixtureIds,
                        PageRequest.of(0, 1, Sort.by("code").ascending())
                );

        assertEquals(2, activePage.getTotalElements());
        assertEquals(2, activePage.getTotalPages());

        assertEquals(
                List.of(roads.getCode(), water.getCode()).stream()
                        .sorted().findFirst().orElseThrow(),
                activePage.getContent().get(0).getCode()
        );

        Page<Department> inactivePage =
                departmentRepository.findByIdInAndActiveFalse(
                        fixtureIds, PageRequest.of(0, 5)
                );

        assertEquals(1, inactivePage.getTotalElements());
        assertEquals(legacy.getCode(),
                inactivePage.getContent().get(0).getCode());
    }
}
