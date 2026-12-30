package com.civicsignal.department;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link DepartmentMembership} entities.
 *
 * <p>Historical (ended) memberships are preserved and returned by history queries.
 * Active membership queries align with PostgreSQL partial indexes.</p>
 */
public interface DepartmentMembershipRepository extends JpaRepository<DepartmentMembership, UUID> {

    @Override
    @EntityGraph(attributePaths = {"user", "department"})
    Optional<DepartmentMembership> findById(UUID id);

   @EntityGraph(attributePaths = {"user", "department"})
List<DepartmentMembership> findByUserIdAndActiveTrue(UUID userId);

    @EntityGraph(attributePaths = {"user", "department"})
    List<DepartmentMembership> findByDepartmentIdAndActiveTrue(UUID departmentId);

    Optional<DepartmentMembership> findByUserIdAndActiveTrueAndPrimaryTrue(UUID userId);

    boolean existsByUserIdAndDepartmentIdAndActiveTrue(UUID userId, UUID departmentId);

    List<DepartmentMembership> findByUserIdOrderByJoinedAtDesc(UUID userId);

    Page<DepartmentMembership> findByUserIdOrderByJoinedAtDesc(UUID userId, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "department"})
    List<DepartmentMembership> findByDepartmentIdOrderByJoinedAtDesc(UUID departmentId);

    @EntityGraph(attributePaths = {"user", "department"})
    Page<DepartmentMembership> findByDepartmentIdOrderByJoinedAtDesc(UUID departmentId, Pageable pageable);

    Page<DepartmentMembership> findByActiveTrue(Pageable pageable);

    Page<DepartmentMembership> findByUserIdInAndActiveTrue(List<UUID> userIds, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "department"})
    Page<DepartmentMembership> findByDepartmentIdAndActiveTrue(UUID departmentId, Pageable pageable);
}
