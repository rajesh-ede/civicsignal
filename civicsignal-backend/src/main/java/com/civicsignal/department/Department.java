package com.civicsignal.department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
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
 * Represents a municipal department responsible for a category of civic issues.
 *
 * <p>PostgreSQL DDL should enforce single case-insensitive functional unique indexes
 * {@code uk_departments_name_lower ON departments (LOWER(name))} and
 * {@code uk_departments_code_lower ON departments (LOWER(code))}, a partial index
 * {@code idx_departments_active ON departments (id) WHERE active = true}, and CHECK constraints
 * for non-blank name and normalized uppercase code. No plain {@code unique = true}
 * constraints are declared on {@code name} or {@code code} to avoid redundant indexes.</p>
 */
@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotBlank
    @Size(min = 2, max = 100)
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @NotBlank
    @Size(min = 2, max = 30)
    @Pattern(
            regexp = "^[A-Z][A-Z0-9_]*$",
            message = "Department code must start with an uppercase letter and contain only uppercase letters, digits, or underscores"
    )
    @Column(name = "code", nullable = false, length = 30)
    private String code;

    @Size(max = 1000)
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Department() {
        // Required by JPA.
    }

    public Department(String name, String code, String description) {
        this.name = requireNonBlank(name, "Department name must not be blank");
        this.code = normalizeCode(requireNonBlank(code, "Department code must not be blank"));
        this.description = normalizeOptionalText(description);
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
            this.code = normalizeCode(this.code);
        }
        this.description = normalizeOptionalText(this.description);
    }

    private static String normalizeCode(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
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
        this.name = requireNonBlank(name, "Department name must not be blank");
    }

    public void updateCode(String code) {
        this.code = normalizeCode(requireNonBlank(code, "Department code must not be blank"));
    }

    public void updateDescription(String description) {
        this.description = normalizeOptionalText(description);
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
        Department other = (Department) o;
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
        return "Department{"
                + "id=" + id
                + ", name='" + name + '\''
                + ", code='" + code + '\''
                + ", active=" + active
                + '}';
    }
}
