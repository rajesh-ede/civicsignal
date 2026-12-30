package com.civicsignal.department;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link Department} entities.
 */
public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    // Uses LOWER(...) explicitly to align with PostgreSQL functional index uk_departments_code_lower.
    @Query("SELECT d FROM Department d WHERE LOWER(d.code) = LOWER(:code)")
    Optional<Department> findByCodeIgnoreCase(@Param("code") String code);

    // Uses LOWER(...) explicitly to align with PostgreSQL functional index uk_departments_code_lower.
    @Query("SELECT COUNT(d) > 0 FROM Department d WHERE LOWER(d.code) = LOWER(:code)")
    boolean existsByCodeIgnoreCase(@Param("code") String code);

    // Uses LOWER(...) explicitly to align with PostgreSQL functional index uk_departments_name_lower.
    @Query("SELECT d FROM Department d WHERE LOWER(d.name) = LOWER(:name)")
    Optional<Department> findByNameIgnoreCase(@Param("name") String name);

    // Uses LOWER(...) explicitly to align with PostgreSQL functional index uk_departments_name_lower.
    @Query("SELECT COUNT(d) > 0 FROM Department d WHERE LOWER(d.name) = LOWER(:name)")
    boolean existsByNameIgnoreCase(@Param("name") String name);

    List<Department> findByActiveTrue();

    Page<Department> findByActiveTrue(Pageable pageable);

    List<Department> findByActiveFalse();

    Page<Department> findByActiveFalse(Pageable pageable);

    List<Department> findByIdInAndActiveTrue(List<UUID> ids);

    List<Department> findByIdInAndActiveFalse(List<UUID> ids);

    Page<Department> findByIdInAndActiveTrue(List<UUID> ids, Pageable pageable);

    Page<Department> findByIdInAndActiveFalse(List<UUID> ids, Pageable pageable);
}
