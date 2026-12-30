package com.civicsignal.issue;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import com.civicsignal.department.Department;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.proxy.HibernateProxy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a real-world civic infrastructure incident and its resolution workflow.
 *
 * <p>Individual citizen submissions are stored separately in {@code IssueReport}.
 * No citizen personal information is stored on this entity.</p>
 */
@Entity
@Table(
        name = "civic_issues",
        indexes = {
                @Index(name = "idx_civic_issues_status_priority", columnList = "status, priority"),
                @Index(name = "idx_civic_issues_category", columnList = "category_id"),
                @Index(name = "idx_civic_issues_department", columnList = "department_id"),
                @Index(name = "idx_civic_issues_created_at", columnList = "created_at DESC"),
                @Index(name = "idx_civic_issues_location", columnList = "latitude, longitude")
        }
)
public class CivicIssue {

    private static final java.util.regex.Pattern ISSUE_CODE_PATTERN =
            java.util.regex.Pattern.compile("^[A-Z0-9][A-Z0-9_-]*$");
    private static final BigDecimal MIN_LAT = BigDecimal.valueOf(-90);
    private static final BigDecimal MAX_LAT = BigDecimal.valueOf(90);
    private static final BigDecimal MIN_LON = BigDecimal.valueOf(-180);
    private static final BigDecimal MAX_LON = BigDecimal.valueOf(180);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotBlank
    @Size(min = 3, max = 32)
    @Pattern(
            regexp = "^[A-Z0-9][A-Z0-9_-]*$",
            message = "Issue code must contain only uppercase letters, digits, underscores, or hyphens"
    )
    @Column(name = "issue_code", nullable = false, updatable = false, length = 32)
    private String issueCode;

    @NotBlank
    @Size(min = 3, max = 150)
    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @NotBlank
    @Size(min = 5, max = 4000)
    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "category_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_civic_issue_category")
    )
    private IssueCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "department_id",
            foreignKey = @ForeignKey(name = "fk_civic_issue_department")
    )
    private Department department;

    @NotNull
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    @Column(name = "latitude", nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @NotNull
    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    @Column(name = "longitude", nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    @Size(max = 300)
    @Column(name = "location_description", length = 300)
    private String locationDescription;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 20)
    private IssuePriority priority;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private CivicIssueStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected CivicIssue() {
        // Required by JPA.
    }

    public CivicIssue(
            String issueCode,
            String title,
            String description,
            IssueCategory category,
            Department department,
            BigDecimal latitude,
            BigDecimal longitude,
            String locationDescription,
            IssuePriority priority
    ) {
        this.issueCode = normalizeAndValidateIssueCode(issueCode);
        this.title = requireLength(title, 3, 150, "Issue title");
        this.description = requireLength(description, 5, 4000, "Issue description");
        this.category = Objects.requireNonNull(category, "Issue category must not be null");
        this.department = department;
        this.latitude = validateCoordinate(latitude, MIN_LAT, MAX_LAT, "Latitude");
        this.longitude = validateCoordinate(longitude, MIN_LON, MAX_LON, "Longitude");
        this.locationDescription = normalizeOptionalText(locationDescription);
        this.priority = Objects.requireNonNull(priority, "Issue priority must not be null");
        this.status = CivicIssueStatus.REPORTED;
        this.resolvedAt = null;
    }

    @PrePersist
    protected void onCreate() {
        validateInvariants();
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        validateInvariants();
        this.updatedAt = Instant.now();
    }

    private void validateInvariants() {
        if (this.status == CivicIssueStatus.RESOLVED && this.resolvedAt == null) {
            throw new IllegalStateException("RESOLVED civic issue must have a resolvedAt timestamp");
        }
        if (this.status != CivicIssueStatus.RESOLVED && this.resolvedAt != null) {
            throw new IllegalStateException("Only a RESOLVED civic issue may have a resolvedAt timestamp");
        }
    }

    private static String normalizeAndValidateIssueCode(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Issue code must not be blank");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (normalized.length() < 3 || normalized.length() > 32
                || !ISSUE_CODE_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Issue code must be 3 to 32 characters containing only uppercase letters, digits, underscores, or hyphens"
            );
        }
        return normalized;
    }

    private static String requireLength(String value, int min, int max, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new IllegalArgumentException(
                    label + " must be between " + min + " and " + max + " characters"
            );
        }
        return trimmed;
    }

    private static BigDecimal validateCoordinate(
            BigDecimal value,
            BigDecimal min,
            BigDecimal max,
            String label
    ) {
        Objects.requireNonNull(value, label + " must not be null");
        if (value.compareTo(min) < 0 || value.compareTo(max) > 0) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max);
        }
        return value.setScale(6, RoundingMode.HALF_UP);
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

    public String getIssueCode() {
        return issueCode;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public IssueCategory getCategory() {
        return category;
    }

    public Department getDepartment() {
        return department;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public String getLocationDescription() {
        return locationDescription;
    }

    public IssuePriority getPriority() {
        return priority;
    }

    public CivicIssueStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void updateDetails(String title, String description, String locationDescription) {
        this.title = requireLength(title, 3, 150, "Issue title");
        this.description = requireLength(description, 5, 4000, "Issue description");
        this.locationDescription = normalizeOptionalText(locationDescription);
    }

    public void assignDepartment(Department department) {
        this.department = Objects.requireNonNull(department, "Department must not be null");
    }

    public void updatePriority(IssuePriority priority) {
        this.priority = Objects.requireNonNull(priority, "Issue priority must not be null");
    }

    public void transitionStatus(CivicIssueStatus targetStatus, Instant timestamp) {
        Objects.requireNonNull(targetStatus, "Target status must not be null");
        if (!this.status.canTransitionTo(targetStatus)) {
            throw new IllegalStateException(
                    "Invalid CivicIssue status transition from " + this.status + " to " + targetStatus
            );
        }
        if (targetStatus == CivicIssueStatus.RESOLVED) {
            Objects.requireNonNull(timestamp, "resolvedAt timestamp is required when marking an issue RESOLVED");
            this.resolvedAt = timestamp;
        } else {
            this.resolvedAt = null;
        }
        this.status = targetStatus;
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
        CivicIssue other = (CivicIssue) o;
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
        return "CivicIssue{"
                + "id=" + id
                + ", issueCode='" + issueCode + '\''
                + ", priority=" + priority
                + ", status=" + status
                + '}';
    }
}
