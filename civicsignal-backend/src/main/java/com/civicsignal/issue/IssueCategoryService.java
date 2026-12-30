package com.civicsignal.issue;

import com.civicsignal.common.exception.BusinessRuleViolationException;
import com.civicsignal.common.exception.InvalidOperationException;
import com.civicsignal.common.exception.ResourceAlreadyExistsException;
import com.civicsignal.common.exception.ResourceNotFoundException;
import com.civicsignal.department.Department;
import com.civicsignal.department.DepartmentRepository;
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
 * Application service managing {@link IssueCategory} records.
 * Categories are soft-deactivated so historical issues and reports remain intact.
 */
@Service
@Transactional(readOnly = true)
public class IssueCategoryService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    private final IssueCategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;

    public IssueCategoryService(
            IssueCategoryRepository categoryRepository,
            DepartmentRepository departmentRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional
    public IssueCategory createCategory(
            String name,
            String code,
            String description,
            UUID defaultDepartmentId
    ) {
        String normalizedName = validateName(name);
        String normalizedCode = normalizeAndValidateCode(code);
        String normalizedDescription = normalizeAndValidateDescription(description);

        if (categoryRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ResourceAlreadyExistsException(
                    "An issue category with name '" + normalizedName + "' already exists"
            );
        }
        if (categoryRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ResourceAlreadyExistsException(
                    "An issue category with code '" + normalizedCode + "' already exists"
            );
        }

        Department defaultDepartment = resolveActiveDepartment(defaultDepartmentId);
        IssueCategory category = new IssueCategory(
                normalizedName, normalizedCode, normalizedDescription, defaultDepartment
        );
        try {
            return categoryRepository.saveAndFlush(category);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "An issue category with the same name or code already exists", ex
            );
        }
    }

    public IssueCategory findById(UUID categoryId) {
        if (categoryId == null) {
            throw new BusinessRuleViolationException("Category ID must not be null");
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Issue category not found with id: " + categoryId
                ));
    }

    public List<IssueCategory> findActiveCategories() {
        return categoryRepository.findByActiveTrue();
    }

    public Page<IssueCategory> findAll(Pageable pageable) {
        return categoryRepository.findAll(pageable);
    }

    public Page<IssueCategory> findActiveCategories(Pageable pageable) {
        return categoryRepository.findByActiveTrue(pageable);
    }

    @Transactional
    public IssueCategory updateCategory(
            UUID categoryId,
            String newName,
            String newCode,
            String newDescription,
            UUID defaultDepartmentId
    ) {
        IssueCategory category = findById(categoryId);
        if (!category.isActive()) {
            throw new InvalidOperationException("Cannot update an inactive issue category; activate it first");
        }
        if (newName == null && newCode == null && newDescription == null && defaultDepartmentId == null) {
            throw new BusinessRuleViolationException("At least one field must be provided to update");
        }

        if (newName != null) {
            String normalizedName = validateName(newName);
            categoryRepository.findByNameIgnoreCase(normalizedName)
                    .filter(existing -> !existing.getId().equals(category.getId()))
                    .ifPresent(existing -> {
                        throw new ResourceAlreadyExistsException(
                                "An issue category with name '" + normalizedName + "' already exists"
                        );
                    });
            category.updateName(normalizedName);
        }

        if (newCode != null) {
            String normalizedCode = normalizeAndValidateCode(newCode);
            categoryRepository.findByCodeIgnoreCase(normalizedCode)
                    .filter(existing -> !existing.getId().equals(category.getId()))
                    .ifPresent(existing -> {
                        throw new ResourceAlreadyExistsException(
                                "An issue category with code '" + normalizedCode + "' already exists"
                        );
                    });
            category.updateCode(normalizedCode);
        }

        if (newDescription != null) {
            category.updateDescription(normalizeAndValidateDescription(newDescription));
        }

        if (defaultDepartmentId != null) {
            category.assignDefaultDepartment(resolveActiveDepartment(defaultDepartmentId));
        }

        try {
            return categoryRepository.saveAndFlush(category);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException(
                    "An issue category with the same name or code already exists", ex
            );
        }
    }

    @Transactional
    public IssueCategory activateCategory(UUID categoryId) {
        IssueCategory category = findById(categoryId);
        if (category.isActive()) {
            throw new InvalidOperationException("Issue category is already active");
        }
        category.activate();
        return categoryRepository.saveAndFlush(category);
    }

    @Transactional
    public IssueCategory deactivateCategory(UUID categoryId) {
        IssueCategory category = findById(categoryId);
        if (!category.isActive()) {
            throw new InvalidOperationException("Issue category is already inactive");
        }
        category.deactivate();
        return categoryRepository.saveAndFlush(category);
    }

    private Department resolveActiveDepartment(UUID departmentId) {
        if (departmentId == null) {
            return null;
        }
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department not found with id: " + departmentId
                ));
        if (!department.isActive()) {
            throw new InvalidOperationException("Cannot link category to an inactive department");
        }
        return department;
    }

    private static String validateName(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Category name must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new BusinessRuleViolationException("Category name must be between 2 and 100 characters");
        }
        return trimmed;
    }

    private static String normalizeAndValidateCode(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessRuleViolationException("Category code must not be blank");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() < 2 || normalized.length() > 40 || !CODE_PATTERN.matcher(normalized).matches()) {
            throw new BusinessRuleViolationException(
                    "Category code must be 2 to 40 characters, start with an uppercase letter, "
                            + "and contain only uppercase letters, digits, or underscores"
            );
        }
        return normalized;
    }

    private static String normalizeAndValidateDescription(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > 1000) {
            throw new BusinessRuleViolationException("Category description must not exceed 1000 characters");
        }
        return trimmed;
    }
}
