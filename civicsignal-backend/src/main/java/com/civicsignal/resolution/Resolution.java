package com.civicsignal.resolution;

import com.civicsignal.assignment.Assignment;
import com.civicsignal.common.enums.ResolutionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.issue.CivicIssue;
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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a field worker's submitted resolution attempt for a {@link CivicIssue}.
 *
 * <p>Submitting a resolution never automatically marks the {@link CivicIssue} as
 * {@code RESOLVED}; a department officer or admin must explicitly review and approve it.</p>
 */
@Entity
@Table(
        name = "resolutions",
        indexes = {
                @Index(name = "idx_resolutions_civic_issue", columnList = "civic_issue_id"),
                @Index(name = "idx_resolutions_assignment", columnList = "assignment_id"),
                @Index(name = "idx_resolutions_status_submitted", columnList = "status, submitted_at DESC"),
                @Index(name = "idx_resolutions_submitted_by", columnList = "submitted_by_id")
        }
)
public class Resolution {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "civic_issue_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_resolution_civic_issue")
    )
    private CivicIssue civicIssue;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "assignment_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_resolution_assignment")
    )
    private Assignment assignment;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "submitted_by_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_resolution_submitted_by")
    )
    private User submittedBy;

    @NotBlank
    @Size(min = 5, max = 4000)
    @Column(name = "work_description", nullable = false, columnDefinition = "TEXT")
    private String workDescription;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ResolutionStatus status;

    @NotNull
    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "reviewed_by_id",
            foreignKey = @ForeignKey(name = "fk_resolution_reviewed_by")
    )
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Size(max = 2000)
    @Column(name = "review_remarks", columnDefinition = "TEXT")
    private String reviewRemarks;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Resolution() {
        // Required by JPA.
    }

    private Resolution(
            CivicIssue civicIssue,
            Assignment assignment,
            User submittedBy,
            String workDescription,
            Instant submittedAt
    ) {
        this.civicIssue = civicIssue;
        this.assignment = assignment;
        this.submittedBy = submittedBy;
        this.workDescription = workDescription;
        this.status = ResolutionStatus.SUBMITTED;
        this.submittedAt = submittedAt;
    }

    public static Resolution submit(
            CivicIssue civicIssue,
            Assignment assignment,
            User submittedBy,
            String workDescription,
            Instant submittedAt
    ) {
        Objects.requireNonNull(civicIssue, "CivicIssue must not be null");
        Objects.requireNonNull(assignment, "Assignment must not be null");
        Objects.requireNonNull(submittedBy, "Submitting user must not be null");
        Objects.requireNonNull(submittedAt, "submittedAt must not be null");

        if (submittedBy.getRole() != UserRole.FIELD_WORKER) {
            throw new IllegalArgumentException("Only a FIELD_WORKER may submit a resolution");
        }
        if (assignment.getCivicIssue() != null
                && !Objects.equals(assignment.getCivicIssue(), civicIssue)
                && (assignment.getCivicIssue().getId() == null
                    || !Objects.equals(assignment.getCivicIssue().getId(), civicIssue.getId()))) {
            throw new IllegalArgumentException("Assignment does not belong to the specified CivicIssue");
        }
        String validatedDescription = validateWorkDescription(workDescription);
        return new Resolution(civicIssue, assignment, submittedBy, validatedDescription, submittedAt);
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
        if (this.submittedAt == null) {
            throw new IllegalStateException("submittedAt must not be null");
        }
        if (this.reviewedAt != null && this.reviewedAt.isBefore(this.submittedAt)) {
            throw new IllegalStateException("reviewedAt cannot be earlier than submittedAt");
        }
        if (this.status == ResolutionStatus.SUBMITTED && (this.reviewedBy != null || this.reviewedAt != null)) {
            throw new IllegalStateException("SUBMITTED resolution must not have review metadata");
        }
        if (this.status.isTerminal() && (this.reviewedBy == null || this.reviewedAt == null)) {
            throw new IllegalStateException("Reviewed resolution must record reviewedBy and reviewedAt");
        }
    }

    private static String validateWorkDescription(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Work description must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < 5 || trimmed.length() > 4000) {
            throw new IllegalArgumentException("Work description must be between 5 and 4000 characters");
        }
        return trimmed;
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

    public CivicIssue getCivicIssue() {
        return civicIssue;
    }

    public Assignment getAssignment() {
        return assignment;
    }

    public User getSubmittedBy() {
        return submittedBy;
    }

    public String getWorkDescription() {
        return workDescription;
    }

    public ResolutionStatus getStatus() {
        return status;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewRemarks() {
        return reviewRemarks;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void approve(User reviewer, Instant reviewedAt, String remarks) {
        applyReview(ResolutionStatus.APPROVED, reviewer, reviewedAt, remarks);
    }

    public void reject(User reviewer, Instant reviewedAt, String remarks) {
        applyReview(ResolutionStatus.REJECTED, reviewer, reviewedAt, remarks);
    }

    private void applyReview(ResolutionStatus decision, User reviewer, Instant reviewedAt, String remarks) {
        if (this.status != ResolutionStatus.SUBMITTED) {
            throw new IllegalStateException("Resolution has already been reviewed");
        }
        Objects.requireNonNull(reviewer, "Reviewer must not be null");
        Objects.requireNonNull(reviewedAt, "reviewedAt must not be null");
        if (reviewer.getRole() != UserRole.DEPARTMENT_OFFICER && reviewer.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only DEPARTMENT_OFFICER or ADMIN may review a resolution");
        }
        if (reviewedAt.isBefore(this.submittedAt)) {
            throw new IllegalArgumentException("reviewedAt cannot be earlier than submittedAt");
        }
        this.status = decision;
        this.reviewedBy = reviewer;
        this.reviewedAt = reviewedAt;
        this.reviewRemarks = normalizeOptionalText(remarks);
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
        Resolution other = (Resolution) o;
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
        return "Resolution{"
                + "id=" + id
                + ", civicIssueId=" + (civicIssue != null ? civicIssue.getId() : null)
                + ", assignmentId=" + (assignment != null ? assignment.getId() : null)
                + ", status=" + status
                + '}';
    }
}
