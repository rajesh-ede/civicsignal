package com.civicsignal.issue;

import com.civicsignal.common.enums.CivicIssueStatus;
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
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.Immutable;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Append-only audit log recording lifecycle events on a {@link CivicIssue}.
 * Marked {@link Immutable} with no mutators so historical entries cannot be rewritten.
 */
@Entity
@Immutable
@Table(
        name = "issue_history",
        indexes = {
                @Index(name = "idx_issue_history_issue_occurred", columnList = "civic_issue_id, occurred_at DESC"),
                @Index(name = "idx_issue_history_actor", columnList = "actor_id")
        }
)
public class IssueHistory {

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
            foreignKey = @ForeignKey(name = "fk_issue_history_civic_issue")
    )
    private CivicIssue civicIssue;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "actor_id",
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_issue_history_actor")
    )
    private User actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", updatable = false, length = 30)
    private CivicIssueStatus previousStatus;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, updatable = false, length = 30)
    private CivicIssueStatus newStatus;

    @NotBlank
    @Size(min = 2, max = 500)
    @Column(name = "action", nullable = false, updatable = false, length = 500)
    private String action;

    @NotNull
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected IssueHistory() {
        // Required by JPA.
    }

    private IssueHistory(
            CivicIssue civicIssue,
            User actor,
            CivicIssueStatus previousStatus,
            CivicIssueStatus newStatus,
            String action,
            Instant occurredAt
    ) {
        this.civicIssue = civicIssue;
        this.actor = actor;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.action = action;
        this.occurredAt = occurredAt;
    }

    public static IssueHistory record(
            CivicIssue civicIssue,
            User actor,
            CivicIssueStatus previousStatus,
            CivicIssueStatus newStatus,
            String action,
            Instant occurredAt
    ) {
        Objects.requireNonNull(civicIssue, "CivicIssue must not be null");
        Objects.requireNonNull(newStatus, "newStatus must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        if (action == null || action.trim().isEmpty()) {
            throw new IllegalArgumentException("History action description must not be blank");
        }
        String trimmedAction = action.trim();
        if (trimmedAction.length() < 2 || trimmedAction.length() > 500) {
            throw new IllegalArgumentException("History action description must be between 2 and 500 characters");
        }
        return new IssueHistory(civicIssue, actor, previousStatus, newStatus, trimmedAction, occurredAt);
    }

    @PrePersist
    protected void onCreate() {
        if (this.occurredAt == null) {
            this.occurredAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public CivicIssue getCivicIssue() {
        return civicIssue;
    }

    public User getActor() {
        return actor;
    }

    public CivicIssueStatus getPreviousStatus() {
        return previousStatus;
    }

    public CivicIssueStatus getNewStatus() {
        return newStatus;
    }

    public String getAction() {
        return action;
    }

    public Instant getOccurredAt() {
        return occurredAt;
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
        IssueHistory other = (IssueHistory) o;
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
        return "IssueHistory{"
                + "id=" + id
                + ", civicIssueId=" + (civicIssue != null ? civicIssue.getId() : null)
                + ", previousStatus=" + previousStatus
                + ", newStatus=" + newStatus
                + ", occurredAt=" + occurredAt
                + '}';
    }
}
