package com.civicsignal.issue;

import com.civicsignal.common.enums.CivicIssueStatus;
import com.civicsignal.common.enums.IssuePriority;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link CivicIssue} entities.
 */
public interface CivicIssueRepository extends JpaRepository<CivicIssue, UUID>, JpaSpecificationExecutor<CivicIssue> {

    @Override
    @EntityGraph(attributePaths = {"category", "department"})
    Optional<CivicIssue> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = {"category", "department"})
    Page<CivicIssue> findAll(Specification<CivicIssue> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "department"})
    @Query("SELECT i FROM CivicIssue i WHERE LOWER(i.issueCode) = LOWER(:issueCode)")
    Optional<CivicIssue> findByIssueCodeIgnoreCase(@Param("issueCode") String issueCode);

    @Query("SELECT COUNT(i) > 0 FROM CivicIssue i WHERE LOWER(i.issueCode) = LOWER(:issueCode)")
    boolean existsByIssueCodeIgnoreCase(@Param("issueCode") String issueCode);

    Page<CivicIssue> findByStatus(CivicIssueStatus status, Pageable pageable);

    Page<CivicIssue> findByPriority(IssuePriority priority, Pageable pageable);

    Page<CivicIssue> findByStatusAndPriority(CivicIssueStatus status, IssuePriority priority, Pageable pageable);

    Page<CivicIssue> findByCategoryId(UUID categoryId, Pageable pageable);

    Page<CivicIssue> findByDepartmentId(UUID departmentId, Pageable pageable);

    Page<CivicIssue> findByDepartmentIdAndStatus(UUID departmentId, CivicIssueStatus status, Pageable pageable);

    Page<CivicIssue> findByCategoryIdAndStatus(UUID categoryId, CivicIssueStatus status, Pageable pageable);
    long countByStatus(CivicIssueStatus status);

    long countByPriority(IssuePriority priority);
}
