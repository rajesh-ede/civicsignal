package com.civicsignal.issue;

import com.civicsignal.department.Department;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a civic issue category (e.g., {@code POTHOLE}, {@code WATER_LEAKAGE}).
 * Optionally links to a default {@link Department} to support future routing.
 *
 * <p>PostgreSQL DDL enforces single case-insensitive functional unique indexes
 * {@code uk_issue_categories_name_lower} and {@code uk_issue_categories_code_lower}.</p>
 */
@Entity
@Table(
        name = "issue_categories",
        indexes = {
                @Index(name = "idx_issue_categories_default_dept", columnList = "default_department_id")
        }
)
public class IssueCategory {

    private static final java.util.regex.Pattern CODE_PATTERN =
            java.util.regex.Pattern.compile("^[A-Z][A-Z0-9_]*$");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotBlank
    @Size(min = 2, max = 100)
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(min = 2, max = 40)
    @Pattern(
            regexp = "^[A-Z][A-Z0-9_]*$",
            message = "Category code must start with an uppercase letter and contain only uppercase letters, digits, or underscores"
    )
    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Size(max = 1000)
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "default_department_id",
            foreignKey = @ForeignKey(name = "fk_issue_category_default_dept")
    )
    private Department defaultDepartment;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IssueCategory() {
        // Required by JPA.
    }

    public IssueCategory(String name, String code, String description, Department defaultDepartment) {
        this.name = validateName(name);
        this.code = normalizeAndValidateCode(code);
        this.description = normalizeOptionalText(description);
        this.defaultDepartment = defaultDepartment;
        this.active = true;
    }

    @PrePersist
    protected void onCreate() {
        normalizeFields();
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        normalizeFields();
        this.updatedAt = Instant.now();
    }

    private void normalizeFields() {
        if (this.name != null) {
            this.name = this.name.trim();
        }
        if (this.code != null) {
            this.code = this.code.trim().toUpperCase(Locale.ROOT);
        }
        this.description = normalizeOptionalText(this.description);
    }

    private static String validateName(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new IllegalArgumentException("Category name must be between 2 and 100 characters");
        }
        return trimmed;
    }

    private static String normalizeAndValidateCode(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Category code must not be blank");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() < 2 || normalized.length() > 40 || !CODE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Category code must be 2 to 40 characters, start with an uppercase letter, "
                            + "and contain only uppercase letters, digits, or underscores"
            );
        }
        return normalized;
    }

    private static String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public Department getDefaultDepartment() {
        return defaultDepartment;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateName(String name) {
        this.name = validateName(name);
    }

    public void updateCode(String code) {
        this.code = normalizeAndValidateCode(code);
    }

    public void updateDescription(String description) {
        this.description = normalizeOptionalText(description);
    }

    public void assignDefaultDepartment(Department department) {
        this.defaultDepartment = department;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null) {
            return false;
        }
        Class<?> otherEffectiveClass = o instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : this.getClass();
        if (thisEffectiveClass != otherEffectiveClass) {
            return false;
        }
        IssueCategory other = (IssueCategory) o;
        return getId() != null && Objects.equals(getId(), other.getId());
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }

    @Override
    public String toString() {
        return "IssueCategory{"
                + "id=" + id
                + ", name='" + name + '\''
                + ", code='" + code + '\''
                + ", active=" + active
                + '}';
    }
}
