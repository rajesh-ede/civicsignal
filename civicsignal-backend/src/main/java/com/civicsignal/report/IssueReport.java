package com.civicsignal.report;

import com.civicsignal.common.enums.IssueReportStatus;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.issue.IssueCategory;
import com.civicsignal.user.User;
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
import jakarta.validation.constraints.Size;
import org.hibernate.proxy.HibernateProxy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents an individual civic issue report submitted by a citizen.
 * Preserved independently even when linked to an existing {@link CivicIssue}.
 */
@Entity
@Table(
        name = "issue_reports",
        indexes = {
                @Index(name = "idx_issue_reports_citizen", columnList = "citizen_id"),
                @Index(name = "idx_issue_reports_civic_issue", columnList = "civic_issue_id"),
                @Index(name = "idx_issue_reports_category", columnList = "category_id"),
                @Index(name = "idx_issue_reports_status_created", columnList = "status, created_at DESC"),
                @Index(name = "idx_issue_reports_location", columnList = "latitude, longitude")
        }
)
public class IssueReport {

    private static final BigDecimal MIN_LAT = BigDecimal.valueOf(-90);
    private static final BigDecimal MAX_LAT = BigDecimal.valueOf(90);
    private static final BigDecimal MIN_LON = BigDecimal.valueOf(-180);
    private static final BigDecimal MAX_LON = BigDecimal.valueOf(180);

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "citizen_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_issue_report_citizen")
    )
    private User citizen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "civic_issue_id",
            foreignKey = @ForeignKey(name = "fk_issue_report_civic_issue")
    )
    private CivicIssue civicIssue;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "category_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_issue_report_category")
    )
    private IssueCategory category;

    @NotBlank
    @Size(min = 5, max = 4000)
    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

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
    @Column(name = "status", nullable = false, length = 30)
    private IssueReportStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IssueReport() {
        // Required by JPA.
    }

    public IssueReport(
            User citizen,
            IssueCategory category,
            String description,
            BigDecimal latitude,
            BigDecimal longitude,
            String locationDescription
    ) {
        this.citizen = Objects.requireNonNull(citizen, "Citizen must not be null");
        this.category = Objects.requireNonNull(category, "Issue category must not be null");
        this.description = validateDescription(description);
        this.latitude = validateCoordinate(latitude, MIN_LAT, MAX_LAT, "Latitude");
        this.longitude = validateCoordinate(longitude, MIN_LON, MAX_LON, "Longitude");
        this.locationDescription = normalizeOptionalText(locationDescription);
        this.status = IssueReportStatus.SUBMITTED;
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
        if (this.status == IssueReportStatus.LINKED && this.civicIssue == null) {
            throw new IllegalStateException("LINKED issue report must reference a CivicIssue");
        }
    }

    private static String validateDescription(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Report description must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < 5 || trimmed.length() > 4000) {
            throw new IllegalArgumentException("Report description must be between 5 and 4000 characters");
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

    public User getCitizen() {
        return citizen;
    }

    public CivicIssue getCivicIssue() {
        return civicIssue;
    }

    public IssueCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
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

    public IssueReportStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateDetails(String description, String locationDescription) {
        if (this.status != IssueReportStatus.SUBMITTED && this.status != IssueReportStatus.UNDER_REVIEW) {
            throw new IllegalStateException(
                    "Cannot update report details while report is in status " + this.status
            );
        }
        this.description = validateDescription(description);
        this.locationDescription = normalizeOptionalText(locationDescription);
    }

    public void linkToIssue(CivicIssue civicIssue) {
        Objects.requireNonNull(civicIssue, "CivicIssue must not be null");
        if (!this.status.canTransitionTo(IssueReportStatus.LINKED)) {
            throw new IllegalStateException(
                    "Cannot link IssueReport in status " + this.status
            );
        }
        this.civicIssue = civicIssue;
        this.status = IssueReportStatus.LINKED;
    }

    public void transitionStatus(IssueReportStatus targetStatus) {
        Objects.requireNonNull(targetStatus, "Target status must not be null");
        if (targetStatus == IssueReportStatus.LINKED && this.civicIssue == null) {
            throw new IllegalStateException("Use linkToIssue(CivicIssue) to transition a report to LINKED");
        }
        if (!this.status.canTransitionTo(targetStatus)) {
            throw new IllegalStateException(
                    "Invalid IssueReport status transition from " + this.status + " to " + targetStatus
            );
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
        IssueReport other = (IssueReport) o;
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
        return "IssueReport{"
                + "id=" + id
                + ", citizenId=" + (citizen != null ? citizen.getId() : null)
                + ", civicIssueId=" + (civicIssue != null ? civicIssue.getId() : null)
                + ", status=" + status
                + '}';
    }
}
