package com.civicsignal.department;

import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void createsDepartmentWithNormalizedCode() {
        when(departmentRepository.existsByNameIgnoreCase("Roads and Infrastructure")).thenReturn(false);
        when(departmentRepository.existsByCodeIgnoreCase("ROADS")).thenReturn(false);
        when(departmentRepository.saveAndFlush(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));

        Department created = departmentService.createDepartment(
                "  Roads and Infrastructure  ",
                "  roads ",
                "  Handles road maintenance  "
        );

        assertEquals("Roads and Infrastructure", created.getName());
        assertEquals("ROADS", created.getCode());
        assertEquals("Handles road maintenance", created.getDescription());
        assertTrue(created.isActive());
    }

    @Test
    void rejectsDuplicateDepartmentNameOrCodeAndInvalidCode() {
        when(departmentRepository.existsByNameIgnoreCase("Water Supply")).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, () ->
                departmentService.createDepartment("Water Supply", "WATER", null));

        when(departmentRepository.existsByNameIgnoreCase("Water Works")).thenReturn(false);
        when(departmentRepository.existsByCodeIgnoreCase("WATER")).thenReturn(true);
        assertThrows(ResourceAlreadyExistsException.class, () ->
                departmentService.createDepartment("Water Works", "water", null));

        assertThrows(BusinessRuleViolationException.class, () ->
                departmentService.createDepartment("Bad Code Dept", "123_BAD", null));
        assertThrows(BusinessRuleViolationException.class, () ->
                departmentService.createDepartment("Bad Code Dept", "ROADS-1", null));
    }

    @Test
    void translatesConcurrentUniqueConstraintOnCreate() {
        when(departmentRepository.existsByNameIgnoreCase("Sanitation")).thenReturn(false);
        when(departmentRepository.existsByCodeIgnoreCase("SANITATION")).thenReturn(false);
        when(departmentRepository.saveAndFlush(any(Department.class)))
                .thenThrow(new DataIntegrityViolationException("uk_departments_code_lower"));

        assertThrows(ResourceAlreadyExistsException.class, () ->
                departmentService.createDepartment("Sanitation", "SANITATION", null));
    }

    @Test
    void updatesActiveDepartmentAndRejectsUpdatesOnInactiveDepartment() {
        UUID id = UUID.randomUUID();
        Department dept = persistedDepartment(id, "Water Supply", "WATER");
        when(departmentRepository.findById(id)).thenReturn(Optional.of(dept));
        when(departmentRepository.findByNameIgnoreCase("Drinking Water Supply")).thenReturn(Optional.empty());
        when(departmentRepository.findByCodeIgnoreCase("WATER_OPS")).thenReturn(Optional.empty());
        when(departmentRepository.saveAndFlush(dept)).thenReturn(dept);

        assertEquals("Drinking Water Supply",
                departmentService.updateName(id, "Drinking Water Supply").getName());
        assertEquals("WATER_OPS",
                departmentService.updateCode(id, "water_ops").getCode());
        assertEquals("Updated description",
                departmentService.updateDescription(id, "Updated description").getDescription());

        assertFalse(departmentService.deactivateDepartment(id).isActive());
        assertThrows(InvalidOperationException.class, () -> departmentService.deactivateDepartment(id));
        assertThrows(InvalidOperationException.class, () -> departmentService.updateName(id, "New Name"));
        assertThrows(InvalidOperationException.class, () -> departmentService.updateCode(id, "NEW_CODE"));
        assertThrows(InvalidOperationException.class, () -> departmentService.updateDescription(id, "Desc"));

        assertTrue(departmentService.activateDepartment(id).isActive());
        assertThrows(InvalidOperationException.class, () -> departmentService.activateDepartment(id));
    }

    @Test
    void rejectsUpdatingNameOrCodeToAnotherDepartmentsValue() {
        UUID id = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        Department dept = persistedDepartment(id, "Water Supply", "WATER");
        Department other = persistedDepartment(otherId, "Roads and Infrastructure", "ROADS");

        when(departmentRepository.findById(id)).thenReturn(Optional.of(dept));
        when(departmentRepository.findByNameIgnoreCase("Roads and Infrastructure"))
                .thenReturn(Optional.of(other));
        when(departmentRepository.findByCodeIgnoreCase("ROADS"))
                .thenReturn(Optional.of(other));

        assertThrows(ResourceAlreadyExistsException.class, () ->
                departmentService.updateName(id, "Roads and Infrastructure"));
        assertThrows(ResourceAlreadyExistsException.class, () ->
                departmentService.updateCode(id, "roads"));
    }

    @Test
    void findsByCodeIgnoreCaseAndThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        Department dept = persistedDepartment(id, "Sanitation", "SANITATION");
        when(departmentRepository.findByCodeIgnoreCase("SANITATION")).thenReturn(Optional.of(dept));
        assertEquals(dept, departmentService.findByCode("sanitation"));

        when(departmentRepository.findByCodeIgnoreCase("UNKNOWN")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> departmentService.findByCode("UNKNOWN"));
    }

    private static Department persistedDepartment(UUID id, String name, String code) {
        Department dept = new Department(name, code, null);
        ReflectionTestUtils.setField(dept, "id", id);
        return dept;
    }
}
