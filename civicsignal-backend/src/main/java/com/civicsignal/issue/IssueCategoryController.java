package com.civicsignal.issue;


import com.civicsignal.issue.dto.CreateIssueCategoryRequest;
import com.civicsignal.issue.dto.IssueCategoryResponse;
import com.civicsignal.issue.dto.UpdateIssueCategoryRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/categories")
public class IssueCategoryController {

    private final IssueCategoryService categoryService;

    public IssueCategoryController(IssueCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // List all active categories
    @GetMapping
    public ResponseEntity<List<IssueCategoryResponse>> getAllCategories() {

        List<IssueCategoryResponse> categories =
                categoryService.findActiveCategories()
                        .stream()
                        .map(IssueCategoryResponse::from)
                        .toList();

        return ResponseEntity.ok(categories);
    }

    // Get category by ID
    @GetMapping("/{categoryId}")
    public ResponseEntity<IssueCategoryResponse> getCategoryById(
            @PathVariable UUID categoryId) {

        IssueCategory category = categoryService.findById(categoryId);

        return ResponseEntity.ok(IssueCategoryResponse.from(category));
    }

    // Create category - ADMIN only
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IssueCategoryResponse> createCategory(
            @Valid @RequestBody CreateIssueCategoryRequest request) {

        IssueCategory category = categoryService.createCategory(
                request.name(),
                request.code(),
                request.description(),
                request.defaultDepartmentId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(IssueCategoryResponse.from(category));
    }

    // Update category - ADMIN only
    @PatchMapping("/{categoryId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IssueCategoryResponse> updateCategory(
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateIssueCategoryRequest request) {

        IssueCategory category = categoryService.updateCategory(
                categoryId,
                request.name(),
                request.code(),
                request.description(),
                request.defaultDepartmentId()
        );

        return ResponseEntity.ok(IssueCategoryResponse.from(category));
    }

    // Activate category - ADMIN only
    @PatchMapping("/{categoryId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IssueCategoryResponse> activateCategory(
            @PathVariable UUID categoryId) {

        IssueCategory category =
                categoryService.activateCategory(categoryId);

        return ResponseEntity.ok(IssueCategoryResponse.from(category));
    }

    // Deactivate category - ADMIN only
    @PatchMapping("/{categoryId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<IssueCategoryResponse> deactivateCategory(
            @PathVariable UUID categoryId) {

        IssueCategory category =
                categoryService.deactivateCategory(categoryId);

        return ResponseEntity.ok(IssueCategoryResponse.from(category));
    }
}

