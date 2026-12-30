package com.civicsignal.assignment;

import com.civicsignal.common.enums.AssignmentStatus;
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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Tracks a historical or active assignment of a {@link CivicIssue} to a {@code FIELD_WORKER}.
 * Previous assignments are preserved when a new assignment is created.
 */
@Entity
@Table(
        name = "assignments",
        indexes = {
                @Index(name = "idx_assignments_issue_status", columnList = "civic_issue_id, status"),
                @Index(name = "idx_assignments_worker_status", columnList = "field_worker_id, status"),
                @Index(name = "idx_assignments_assigned_by", columnList = "assigned_by_id"),
                @Index(name = "idx_assignments_assigned_at", columnList = "assigned_at DESC")
        }
)
public class Assignment {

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
            foreignKey = @ForeignKey(name = "fk_assignment_civic_issue")
    )
    private CivicIssue civicIssue;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "field_worker_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_assignment_field_worker")
    )
    private User fieldWorker;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "assigned_by_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_assignment_assigned_by")
    )
    private User assignedBy;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AssignmentStatus status;

    @NotNull
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Size(max = 2000)
    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Assignment() {
        // Required by JPA.
    }

    private Assignment(
            CivicIssue civicIssue,
            User fieldWorker,
            User assignedBy,
            Instant assignedAt,
            String notes
    ) {
        this.civicIssue = civicIssue;
        this.fieldWorker = fieldWorker;
        this.assignedBy = assignedBy;
        this.status = AssignmentStatus.ASSIGNED;
        this.assignedAt = assignedAt;
        this.notes = normalizeOptionalText(notes);
    }

    public static Assignment create(
            CivicIssue civicIssue,
            User fieldWorker,
            User assignedBy,
            Instant assignedAt,
            String notes
    ) {
        Objects.requireNonNull(civicIssue, "CivicIssue must not be null");
        Objects.requireNonNull(fieldWorker, "Field worker must not be null");
        Objects.requireNonNull(assignedBy, "Assigning officer must not be null");
        Objects.requireNonNull(assignedAt, "assignedAt must not be null");

        if (fieldWorker.getRole() != UserRole.FIELD_WORKER) {
            throw new IllegalArgumentException("Assignment target user must have role FIELD_WORKER");
        }
        if (assignedBy.getRole() != UserRole.DEPARTMENT_OFFICER && assignedBy.getRole() != UserRole.ADMIN) {
            throw new IllegalArgumentException("Only DEPARTMENT_OFFICER or ADMIN may assign issues");
        }

        return new Assignment(civicIssue, fieldWorker, assignedBy, assignedAt, notes);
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
        if (this.assignedAt == null) {
            throw new IllegalStateException("assignedAt must not be null");
        }
        if (this.startedAt != null && this.startedAt.isBefore(this.assignedAt)) {
            throw new IllegalStateException("startedAt cannot be earlier than assignedAt");
        }
        if (this.completedAt != null && this.completedAt.isBefore(this.assignedAt)) {
            throw new IllegalStateException("completedAt cannot be earlier than assignedAt");
        }
        if (this.startedAt != null && this.completedAt != null && this.completedAt.isBefore(this.startedAt)) {
            throw new IllegalStateException("completedAt cannot be earlier than startedAt");
        }
        if (this.status == AssignmentStatus.IN_PROGRESS && this.startedAt == null) {
            throw new IllegalStateException("IN_PROGRESS assignment must have a startedAt timestamp");
        }
        if (this.status == AssignmentStatus.COMPLETED && this.completedAt == null) {
            throw new IllegalStateException("COMPLETED assignment must have a completedAt timestamp");
        }
        if (this.status != AssignmentStatus.COMPLETED && this.completedAt != null) {
            throw new IllegalStateException("Only a COMPLETED assignment may have a completedAt timestamp");
        }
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

    public User getFieldWorker() {
        return fieldWorker;
    }

    public User getAssignedBy() {
        return assignedBy;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void accept() {
        transitionTo(AssignmentStatus.ACCEPTED);
    }

    public void start(Instant startedAt) {
        Objects.requireNonNull(startedAt, "startedAt must not be null");
        if (startedAt.isBefore(this.assignedAt)) {
            throw new IllegalArgumentException("startedAt cannot be earlier than assignedAt");
        }
        transitionTo(AssignmentStatus.IN_PROGRESS);
        this.startedAt = startedAt;
    }

    public void complete(Instant completedAt) {
        Objects.requireNonNull(completedAt, "completedAt must not be null");
        if (completedAt.isBefore(this.assignedAt)) {
            throw new IllegalArgumentException("completedAt cannot be earlier than assignedAt");
        }
        if (this.startedAt != null && completedAt.isBefore(this.startedAt)) {
            throw new IllegalArgumentException("completedAt cannot be earlier than startedAt");
        }
        transitionTo(AssignmentStatus.COMPLETED);
        this.completedAt = completedAt;
    }

    public void cancel(String reason) {
        transitionTo(AssignmentStatus.CANCELLED);
        if (reason != null && !reason.trim().isEmpty()) {
            this.notes = reason.trim();
        }
    }

    public void updateNotes(String notes) {
        this.notes = normalizeOptionalText(notes);
    }

    private void transitionTo(AssignmentStatus target) {
        if (!this.status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Invalid Assignment status transition from " + this.status + " to " + target
            );
        }
        this.status = target;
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
        Assignment other = (Assignment) o;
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
        return "Assignment{"
                + "id=" + id
                + ", civicIssueId=" + (civicIssue != null ? civicIssue.getId() : null)
                + ", fieldWorkerId=" + (fieldWorker != null ? fieldWorker.getId() : null)
                + ", status=" + status
                + '}';
    }
}
