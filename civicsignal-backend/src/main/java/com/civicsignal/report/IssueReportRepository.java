
package com.civicsignal.report;

import com.civicsignal.common.enums.IssueReportStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link IssueReport} entities.
 */
public interface IssueReportRepository extends JpaRepository<IssueReport, UUID> {

    @Override
    @EntityGraph(attributePaths = {
            "citizen", "category", "civicIssue", "civicIssue.department"
    })
    Optional<IssueReport> findById(UUID id);

    @EntityGraph(attributePaths = {"citizen", "category", "civicIssue"})
    List<IssueReport> findByCitizenIdOrderByCreatedAtDesc(UUID citizenId);

    @EntityGraph(attributePaths = {"citizen", "category", "civicIssue"})
    Page<IssueReport> findByCitizenIdOrderByCreatedAtDesc(
            UUID citizenId, Pageable pageable
    );

    @EntityGraph(attributePaths = {"citizen", "category", "civicIssue"})
    List<IssueReport> findByCivicIssueIdOrderByCreatedAtDesc(UUID civicIssueId);

    @EntityGraph(attributePaths = {"citizen", "category", "civicIssue"})
    Page<IssueReport> findByCivicIssueIdOrderByCreatedAtDesc(
            UUID civicIssueId, Pageable pageable
    );

    Page<IssueReport> findByCategoryId(UUID categoryId, Pageable pageable);

    Page<IssueReport> findByStatusOrderByCreatedAtDesc(
            IssueReportStatus status, Pageable pageable
    );

    long countByCivicIssueId(UUID civicIssueId);

    long countByStatus(IssueReportStatus status);

    /**
     * Retrieves unlinked incoming reports belonging to the supplied departments.
     */
    @EntityGraph(attributePaths = {
            "citizen", "category", "category.defaultDepartment", "civicIssue"
    })
    @Query("""
            SELECT r
            FROM IssueReport r
            WHERE r.civicIssue IS NULL
              AND r.status IN :statuses
              AND r.category.defaultDepartment.id IN :departmentIds
            ORDER BY r.createdAt DESC
            """)
    Page<IssueReport> findIncomingReports(
            @Param("departmentIds") Collection<UUID> departmentIds,
            @Param("statuses") Collection<IssueReportStatus> statuses,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM IssueReport r WHERE r.id = :reportId")
    Optional<IssueReport> findByIdForUpdate(
            @Param("reportId") UUID reportId
    );
}
