package com.civicsignal.resolution;

import com.civicsignal.common.enums.ResolutionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Resolution} entities.
 */
public interface ResolutionRepository extends JpaRepository<Resolution, UUID> {

    @Override
    @EntityGraph(attributePaths = {"civicIssue", "civicIssue.department", "assignment", "submittedBy", "reviewedBy"})
    Optional<Resolution> findById(UUID id);

    @EntityGraph(attributePaths = {"civicIssue", "assignment", "submittedBy", "reviewedBy"})
    List<Resolution> findByAssignmentIdOrderBySubmittedAtDesc(UUID assignmentId);

    @EntityGraph(attributePaths = {"civicIssue", "assignment", "submittedBy", "reviewedBy"})
    List<Resolution> findByCivicIssueIdOrderBySubmittedAtDesc(UUID civicIssueId);

    @EntityGraph(attributePaths = {"civicIssue", "assignment", "submittedBy", "reviewedBy"})
    Page<Resolution> findByCivicIssueIdOrderBySubmittedAtDesc(UUID civicIssueId, Pageable pageable);

    Page<Resolution> findByStatusOrderBySubmittedAtDesc(ResolutionStatus status, Pageable pageable);

    boolean existsByAssignmentIdAndStatus(UUID assignmentId, ResolutionStatus status);
    long countByStatus(ResolutionStatus status);
}
