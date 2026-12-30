package com.civicsignal.department;

import com.civicsignal.user.User;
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
import jakarta.validation.constraints.NotNull;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Tracks a historical or active assignment between a staff user
 * ({@code DEPARTMENT_OFFICER} or {@code FIELD_WORKER}) and a {@link Department}.
 *
 * <p>Ended memberships are preserved permanently for auditing; rejoining the same
 * department must create a new record via {@link #create(User, Department, boolean, Instant)}.</p>
 *
 * <p>PostgreSQL DDL should enforce:</p>
 * <ul>
 *   <li>Partial unique index {@code uk_dm_active_user_department ON department_memberships (user_id, department_id) WHERE active = true}</li>
 *   <li>Partial unique index {@code uk_dm_active_user_primary ON department_memberships (user_id) WHERE is_primary = true AND active = true}</li>
 *   <li>Partial index {@code idx_dm_active_department ON department_memberships (department_id) WHERE active = true}</li>
 *   <li>CHECK constraints ensuring {@code ended_at >= joined_at}, consistency between {@code active} and {@code ended_at},
 *       and {@code is_primary = false} when {@code active = false}.</li>
 * </ul>
 */
@Entity
@Table(
        name = "department_memberships",
        indexes = {
                @Index(name = "idx_dm_user_joined_at", columnList = "user_id, joined_at DESC")
        }
)
public class DepartmentMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_dm_user")
    )
    private User user;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "department_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_dm_department")
    )
    private Department department;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Column(name = "active", nullable = false)
    private boolean active;

    @NotNull
    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DepartmentMembership() {
        // Required by JPA.
    }

    private DepartmentMembership(
            User user,
            Department department,
            boolean primary,
            Instant joinedAt
    ) {
        this.user = user;
        this.department = department;
        this.primary = primary;
        this.active = true;
        this.joinedAt = joinedAt;
        this.endedAt = null;
    }

    /**
     * Creates a new active department membership for a staff user in an active department.
     */
    public static DepartmentMembership create(
            User user,
            Department department,
            boolean primary,
            Instant joinedAt
    ) {
        Objects.requireNonNull(user, "User must not be null");
        Objects.requireNonNull(department, "Department must not be null");
        Objects.requireNonNull(joinedAt, "joinedAt must not be null");

        if (user.getRole() == null || !user.getRole().isDepartmentStaff()) {
            throw new IllegalArgumentException(
                    "Only DEPARTMENT_OFFICER and FIELD_WORKER users can hold department memberships"
            );
        }
        if (!department.isActive()) {
            throw new IllegalStateException("Cannot create a membership for an inactive department");
        }
        return new DepartmentMembership(user, department, primary, joinedAt);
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
        if (this.joinedAt == null) {
            throw new IllegalStateException("joinedAt must not be null");
        }
        if (this.endedAt != null && this.endedAt.isBefore(this.joinedAt)) {
            throw new IllegalStateException("endedAt cannot be earlier than joinedAt");
        }
        if (this.active && this.endedAt != null) {
            throw new IllegalStateException("Active membership cannot have an endedAt timestamp");
        }
        if (!this.active && this.endedAt == null) {
            throw new IllegalStateException("Ended membership must have an endedAt timestamp");
        }
        if (!this.active && this.primary) {
            throw new IllegalStateException("Inactive membership cannot be marked as primary");
        }
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Department getDepartment() {
        return department;
    }

    public boolean isPrimary() {
        return primary;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Permanently ends this membership record while preserving its history.
     * Ended memberships cannot be reactivated; create a new record when rejoining.
     */
    public void end(Instant endedAt) {
        Objects.requireNonNull(endedAt, "endedAt must not be null");
        if (!this.active) {
            throw new IllegalStateException("Department membership is already ended");
        }
        if (endedAt.isBefore(this.joinedAt)) {
            throw new IllegalArgumentException("endedAt cannot be earlier than joinedAt");
        }
        this.active = false;
        this.primary = false;
        this.endedAt = endedAt;
    }

    /**
     * Marks this active membership as the user's primary department.
     */
    public void markPrimary() {
        if (!this.active) {
            throw new IllegalStateException("Cannot mark an ended membership as primary");
        }
        this.primary = true;
    }

    /**
     * Clears the primary flag on this membership.
     */
    public void clearPrimary() {
        this.primary = false;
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
        DepartmentMembership other = (DepartmentMembership) o;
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
        return "DepartmentMembership{"
                + "id=" + id
                + ", userId=" + (user != null ? user.getId() : null)
                + ", departmentId=" + (department != null ? department.getId() : null)
                + ", primary=" + primary
                + ", active=" + active
                + ", joinedAt=" + joinedAt
                + ", endedAt=" + endedAt
                + '}';
    }
}
