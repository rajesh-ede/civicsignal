
package com.civicsignal.assignment;

import com.civicsignal.common.enums.AssignmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Assignment} entities.
 */
public interface AssignmentRepository extends JpaRepository<Assignment, UUID> {

    @Override
    @EntityGraph(attributePaths = {
            "civicIssue",
            "civicIssue.department",
            "fieldWorker",
            "assignedBy"
    })
    Optional<Assignment> findById(UUID id);

    @EntityGraph(attributePaths = {"civicIssue", "fieldWorker", "assignedBy"})
    List<Assignment> findByCivicIssueIdOrderByAssignedAtDesc(UUID civicIssueId);

    @EntityGraph(attributePaths = {"civicIssue", "fieldWorker", "assignedBy"})
    Page<Assignment> findByCivicIssueIdOrderByAssignedAtDesc(
            UUID civicIssueId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"civicIssue", "fieldWorker", "assignedBy"})
    List<Assignment> findByFieldWorkerIdOrderByAssignedAtDesc(UUID fieldWorkerId);

    @EntityGraph(attributePaths = {"civicIssue", "fieldWorker", "assignedBy"})
    Page<Assignment> findByFieldWorkerIdOrderByAssignedAtDesc(
            UUID fieldWorkerId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"civicIssue", "fieldWorker", "assignedBy"})
    Page<Assignment> findByFieldWorkerIdAndStatusOrderByAssignedAtDesc(
            UUID fieldWorkerId,
            AssignmentStatus status,
            Pageable pageable
    );

    // Fetch assignments matching multiple statuses.
    @EntityGraph(attributePaths = {"civicIssue", "fieldWorker", "assignedBy"})
    Page<Assignment> findByFieldWorkerIdAndStatusInOrderByAssignedAtDesc(
            UUID fieldWorkerId,
            List<AssignmentStatus> statuses,
            Pageable pageable
    );

    List<Assignment> findByCivicIssueIdAndStatus(
            UUID civicIssueId,
            AssignmentStatus status
    );

    long countByStatus(AssignmentStatus status);
}
