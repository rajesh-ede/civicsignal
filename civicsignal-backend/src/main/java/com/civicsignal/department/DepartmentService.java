package com.civicsignal.department;

import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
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
 * Application service encapsulating business rules for {@link Department} management.
 *
 * <p>Departments are intentionally deactivated rather than deleted so historical
 * membership records and future civic issue references remain intact.</p>
 */
@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]*$");
    private static final int MIN_NAME_LENGTH = 2;
    private static final int MAX_NAME_LENGTH = 100;
    private static final int MIN_CODE_LENGTH = 2;
    private static final int MAX_CODE_LENGTH = 30;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public Department createDepartment(String name, String code, String description) {
        String normalizedName = validateName(name);
        String normalizedCode = normalizeAndValidateCode(code);
        String normalizedDescription = normalizeAndValidateDescription(description);

        if (departmentRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ResourceAlreadyExistsException(
                    "A department with name '" + normalizedName + "' already exists"
            );
        }
        if (departmentRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ResourceAlreadyExistsException(
                    "A department with code '" + normalizedCode + "' already exists"
            );
        }

        Department department = new Department(normalizedName, normalizedCode, normalizedDescription);
        try {
            return departmentRepository.saveAndFlush(department);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "A department with the same name or code already exists",
                    ex
            );
        }
    }

    public Department findById(UUID departmentId) {
        if (departmentId == null) {
            throw new BusinessRuleViolationException("Department ID must not be null");
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + departmentId));
    }

    public Department findByCode(String code) {
        String normalizedCode = normalizeAndValidateCode(code);
        return departmentRepository.findByCodeIgnoreCase(normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with code: " + normalizedCode));
    }

    public Page<Department> findAll(Pageable pageable) {
        return departmentRepository.findAll(pageable);
    }

    public List<Department> findActiveDepartments() {
        return departmentRepository.findByActiveTrue();
    }

    public Page<Department> findActiveDepartments(Pageable pageable) {
        return departmentRepository.findByActiveTrue(pageable);
    }

    @Transactional
    public Department updateName(UUID departmentId, String newName) {
        Department department = requireActiveDepartment(departmentId);
        String normalizedName = validateName(newName);

        departmentRepository.findByNameIgnoreCase(normalizedName)
                .filter(existing -> !existing.getId().equals(department.getId()))
                .ifPresent(existing -> {
                    throw new ResourceAlreadyExistsException(
                            "A department with name '" + normalizedName + "' already exists"
                    );
                });

        department.updateName(normalizedName);
        try {
            return departmentRepository.saveAndFlush(department);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "A department with name '" + normalizedName + "' already exists",
                    ex
            );
        }
    }

    @Transactional
    public Department updateCode(UUID departmentId, String newCode) {
        Department department = requireActiveDepartment(departmentId);
        String normalizedCode = normalizeAndValidateCode(newCode);

        departmentRepository.findByCodeIgnoreCase(normalizedCode)
                .filter(existing -> !existing.getId().equals(department.getId()))
                .ifPresent(existing -> {
                    throw new ResourceAlreadyExistsException(
                            "A department with code '" + normalizedCode + "' already exists"
                    );
                });

        department.updateCode(normalizedCode);
        try {
            return departmentRepository.saveAndFlush(department);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "A department with code '" + normalizedCode + "' already exists",
                    ex
            );
        }
    }

    @Transactional
    public Department updateDescription(UUID departmentId, String newDescription) {
        Department department = requireActiveDepartment(departmentId);
        String normalizedDescription = normalizeAndValidateDescription(newDescription);
        department.updateDescription(normalizedDescription);
        return departmentRepository.saveAndFlush(department);
    }

    /**
     * Atomically applies partial updates for any non-null department fields.
     */
    @Transactional
    public Department updateDepartment(UUID departmentId, String newName, String newCode, String newDescription) {
        if (newName == null && newCode == null && newDescription == null) {
            throw new BusinessRuleViolationException("At least one field must be provided to update");
        }
        Department department = requireActiveDepartment(departmentId);
        if (newName != null) {
            department = updateName(departmentId, newName);
        }
        if (newCode != null) {
            department = updateCode(departmentId, newCode);
        }
        if (newDescription != null) {
            department = updateDescription(departmentId, newDescription);
        }
        return department;
    }

    @Transactional
    public Department activateDepartment(UUID departmentId) {
        Department department = findById(departmentId);
        if (department.isActive()) {
            throw new InvalidOperationException("Department is already active");
        }
        department.activate();
        return departmentRepository.saveAndFlush(department);
    }

    @Transactional
    public Department deactivateDepartment(UUID departmentId) {
        Department department = findById(departmentId);
        if (!department.isActive()) {
            throw new InvalidOperationException("Department is already inactive");
        }
        department.deactivate();
        return departmentRepository.saveAndFlush(department);
    }

    private Department requireActiveDepartment(UUID departmentId) {
        Department department = findById(departmentId);
        if (!department.isActive()) {
            throw new InvalidOperationException("Cannot modify an inactive department; activate it first");
        }
        return department;
    }

    private static String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Department name must not be blank");
        }
        String trimmed = name.trim();
        if (trimmed.length() < MIN_NAME_LENGTH || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleViolationException(
                    "Department name must be between " + MIN_NAME_LENGTH + " and " + MAX_NAME_LENGTH + " characters"
            );
        }
        return trimmed;
    }

    private static String normalizeAndValidateCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Department code must not be blank");
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() < MIN_CODE_LENGTH
                || normalized.length() > MAX_CODE_LENGTH
                || !CODE_PATTERN.matcher(normalized).matches()) {
            throw new BusinessRuleViolationException(
                    "Department code must be 2 to 30 characters, start with an uppercase letter, "
                            + "and contain only uppercase letters, digits, or underscores"
            );
        }
        return normalized;
    }

    private static String normalizeAndValidateDescription(String description) {
        if (description == null || description.trim().isEmpty()) {
            return null;
        }
        String trimmed = description.trim();
        if (trimmed.length() > MAX_DESCRIPTION_LENGTH) {
            throw new BusinessRuleViolationException(
                    "Department description must not exceed " + MAX_DESCRIPTION_LENGTH + " characters"
            );
        }
        return trimmed;
    }
}
