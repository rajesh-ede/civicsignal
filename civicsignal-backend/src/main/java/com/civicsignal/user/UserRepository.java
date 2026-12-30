package com.civicsignal.user;

import com.civicsignal.common.enums.AccountStatus;
import com.civicsignal.common.enums.UserRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link User} entities.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    // Uses LOWER(...) explicitly to align with PostgreSQL functional index uk_users_email_lower.
    @Query("SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    Optional<User> findByEmailIgnoreCase(@Param("email") String email);

    // Uses LOWER(...) explicitly to align with PostgreSQL functional index uk_users_email_lower.
    @Query("SELECT COUNT(u) > 0 FROM User u WHERE LOWER(u.email) = LOWER(:email)")
    boolean existsByEmailIgnoreCase(@Param("email") String email);

    List<User> findByRole(UserRole role);

    Page<User> findByRole(UserRole role, Pageable pageable);

    List<User> findByStatus(AccountStatus status);

    Page<User> findByStatus(AccountStatus status, Pageable pageable);

    List<User> findByRoleAndStatus(UserRole role, AccountStatus status);

    Page<User> findByRoleAndStatus(UserRole role, AccountStatus status, Pageable pageable);

    List<User> findByIdInAndRole(List<UUID> ids, UserRole role);

    Page<User> findByIdInAndRole(List<UUID> ids, UserRole role, Pageable pageable);

    List<User> findByIdInAndStatus(List<UUID> ids, AccountStatus status);

    Page<User> findByIdInAndStatus(List<UUID> ids, AccountStatus status, Pageable pageable);

    List<User> findByIdInAndRoleAndStatus(List<UUID> ids, UserRole role, AccountStatus status);

    Page<User> findByIdInAndRoleAndStatus(List<UUID> ids, UserRole role, AccountStatus status, Pageable pageable);

    default List<User> findActiveUsers() {
        return findByStatus(AccountStatus.ACTIVE);
    }

    default Page<User> findActiveUsers(Pageable pageable) {
        return findByStatus(AccountStatus.ACTIVE, pageable);
    }

    long countByRole(UserRole role);

long countByStatus(AccountStatus status);
}
