package com.civicsignal.intelligence;

import com.civicsignal.common.enums.DuplicateSuggestionStatus;
import com.civicsignal.common.enums.UserRole;
import com.civicsignal.issue.CivicIssue;
import com.civicsignal.report.IssueReport;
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
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import org.hibernate.proxy.HibernateProxy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Records a suggested duplicate match between an {@link IssueReport} and an existing
 * {@link CivicIssue}. Suggestions never silently merge reports or alter issue ownership.
 */
@Entity
@Table(
        name = "duplicate_suggestions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_dup_suggestion_report_issue",
                        columnNames = {"source_report_id", "suggested_issue_id"}
                )
        },
        indexes = {
                @Index(name = "idx_dup_suggestions_status_created", columnList = "status, created_at DESC"),
                @Index(name = "idx_dup_suggestions_issue", columnList = "suggested_issue_id")
        }
)
public class DuplicateSuggestion {

    private static final BigDecimal MIN_SCORE = BigDecimal.ZERO;
    private static final BigDecimal MAX_SCORE = BigDecimal.ONE;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "source_report_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_dup_suggestion_report")
    )
    private IssueReport sourceReport;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "suggested_issue_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_dup_suggestion_issue")
    )
    private CivicIssue suggestedIssue;

    @DecimalMin("0.0")
    @DecimalMax("1.0")
    @Column(name = "similarity_score", precision = 5, scale = 4)
    private BigDecimal similarityScore;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DuplicateSuggestionStatus status;

    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "reviewed_by_id",
            foreignKey = @ForeignKey(name = "fk_dup_suggestion_reviewed_by")
    )
    private User reviewedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DuplicateSuggestion() {
        // Required by JPA.
    }

    private DuplicateSuggestion(
            IssueReport sourceReport,
            CivicIssue suggestedIssue,
            BigDecimal similarityScore,
            Instant createdAt
    ) {
        this.sourceReport = sourceReport;
        this.suggestedIssue = suggestedIssue;
        this.similarityScore = similarityScore;
        this.status = DuplicateSuggestionStatus.PENDING;
        this.createdAt = createdAt;
    }

    public static DuplicateSuggestion create(
            IssueReport sourceReport,
            CivicIssue suggestedIssue,
            BigDecimal similarityScore,
            Instant createdAt
    ) {
        Objects.requireNonNull(sourceReport, "Source report must not be null");
        Objects.requireNonNull(suggestedIssue, "Suggested CivicIssue must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        BigDecimal normalizedScore = null;
        if (similarityScore != null) {
            if (similarityScore.compareTo(MIN_SCORE) < 0 || similarityScore.compareTo(MAX_SCORE) > 0) {
                throw new IllegalArgumentException("Similarity score must be between 0.0 and 1.0");
            }
            normalizedScore = similarityScore.setScale(4, RoundingMode.HALF_UP);
        }

        return new DuplicateSuggestion(sourceReport, suggestedIssue, normalizedScore, createdAt);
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
        if (this.createdAt == null) {
            throw new IllegalStateException("createdAt must not be null");
        }
        if (this.reviewedAt != null && this.reviewedAt.isBefore(this.createdAt)) {
            throw new IllegalStateException("reviewedAt cannot be earlier than createdAt");
        }
        if (this.status == DuplicateSuggestionStatus.PENDING
                && (this.reviewedAt != null || this.reviewedBy != null)) {
            throw new IllegalStateException("PENDING duplicate suggestion must not have review metadata");
        }
        if (this.status.isTerminal() && (this.reviewedAt == null || this.reviewedBy == null)) {
            throw new IllegalStateException("Reviewed duplicate suggestion must record reviewedBy and reviewedAt");
        }
    }

    public UUID getId() {
        return id;
    }

    public IssueReport getSourceReport() {
        return sourceReport;
    }

    public CivicIssue getSuggestedIssue() {
        return suggestedIssue;
    }

    public BigDecimal getSimilarityScore() {
        return similarityScore;
    }

    public DuplicateSuggestionStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void accept(User reviewer, Instant reviewedAt) {
        applyReview(DuplicateSuggestionStatus.ACCEPTED, reviewer, reviewedAt);
    }

    public void reject(User reviewer, Instant reviewedAt) {
        applyReview(DuplicateSuggestionStatus.REJECTED, reviewer, reviewedAt);
    }

    private void applyReview(DuplicateSuggestionStatus decision, User reviewer, Instant reviewedAt) {
        if (this.status != DuplicateSuggestionStatus.PENDING) {
            throw new IllegalStateException("Duplicate suggestion has already been reviewed");
        }
        Objects.requireNonNull(reviewer, "Reviewer must not be null");
        Objects.requireNonNull(reviewedAt, "reviewedAt must not be null");
        if (reviewer.getRole() != UserRole.DEPARTMENT_OFFICER && reviewer.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only DEPARTMENT_OFFICER or ADMIN may review duplicate suggestions");
        }
        if (reviewedAt.isBefore(this.createdAt)) {
            throw new IllegalArgumentException("reviewedAt cannot be earlier than createdAt");
        }
        this.status = decision;
        this.reviewedBy = reviewer;
        this.reviewedAt = reviewedAt;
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
        DuplicateSuggestion other = (DuplicateSuggestion) o;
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
        return "DuplicateSuggestion{"
                + "id=" + id
                + ", sourceReportId=" + (sourceReport != null ? sourceReport.getId() : null)
                + ", suggestedIssueId=" + (suggestedIssue != null ? suggestedIssue.getId() : null)
                + ", similarityScore=" + similarityScore
                + ", status=" + status
                + '}';
    }
}
