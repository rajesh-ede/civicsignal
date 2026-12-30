package com.civicsignal.issue;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link IssueCategory} entities.
 */
public interface IssueCategoryRepository extends JpaRepository<IssueCategory, UUID> {

    @Override
    @EntityGraph(attributePaths = {"defaultDepartment"})
    Optional<IssueCategory> findById(UUID id);

    @Override
    @EntityGraph(attributePaths = {"defaultDepartment"})
    Page<IssueCategory> findAll(Pageable pageable);

    @Query("SELECT c FROM IssueCategory c WHERE LOWER(c.code) = LOWER(:code)")
    Optional<IssueCategory> findByCodeIgnoreCase(@Param("code") String code);

    @Query("SELECT COUNT(c) > 0 FROM IssueCategory c WHERE LOWER(c.code) = LOWER(:code)")
    boolean existsByCodeIgnoreCase(@Param("code") String code);

    @Query("SELECT c FROM IssueCategory c WHERE LOWER(c.name) = LOWER(:name)")
    Optional<IssueCategory> findByNameIgnoreCase(@Param("name") String name);

    @Query("SELECT COUNT(c) > 0 FROM IssueCategory c WHERE LOWER(c.name) = LOWER(:name)")
    boolean existsByNameIgnoreCase(@Param("name") String name);

    @EntityGraph(attributePaths = {"defaultDepartment"})
    List<IssueCategory> findByActiveTrue();

    @EntityGraph(attributePaths = {"defaultDepartment"})
    Page<IssueCategory> findByActiveTrue(Pageable pageable);

    List<IssueCategory> findByActiveFalse();
}
