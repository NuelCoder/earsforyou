package com.therapy.earsforyou.repositories;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.therapy.earsforyou.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.therapy.earsforyou.model.entities.User;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User>findByUserId(Long userId);

    boolean existsByEmail(String email);

    Optional<User>findByEmail(String email);

    List<User> findByCreatedAt(LocalDateTime createdAt);

    Page<User> findByRoleAndSuspendedFalse(Role role, Pageable pageable);

    @Query(value = "SELECT * FROM users WHERE email = ?1", nativeQuery = true)
    Optional<User> findAnyByEmailIncludingDeleted(String email);

    List<User> findByLastActiveAtBeforeAndSuspendedFalse(LocalDateTime cutoffDate);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM users WHERE deleted = true AND updated_at < ?1", nativeQuery = true)
    void permanentlyDeleteExpiredAccounts(LocalDateTime cutoffDate);

    long count();
    long countByRole(Role role);
    long countBySuspendedFalseAndRole(Role role);
    long countBySuspendedTrueAndRole(Role role);
    long countByActiveTrue();
    long countByDeletedFalse();
    long countBySuspendedFalseAndDeletedFalse();
    long countBySuspendedTrueAndDeletedFalse();


    @Query("SELECT u FROM User u WHERE u.deleted = false " +
            "AND (:search IS NULL OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:role IS NULL OR u.role = :role) " +
            "AND (:isSuspended IS NULL OR u.suspended = :isSuspended)")
    Page<User> searchAndFilterUsers(
            @Param("search") String search,
            @Param("role") Role role,
            @Param("isSuspended") Boolean isSuspended,
            Pageable pageable
    );

    @Query(value = "SELECT DATE(last_active_at) as logDate, COUNT(user_id) as activeCount " +
            "FROM users " +
            "WHERE last_active_at >= CURRENT_DATE - 7 " +
            "GROUP BY DATE(last_active_at) " +
            "ORDER BY logDate ASC",
            nativeQuery = true)
    List<Object[]> getDailyActiveUsersLast7Days();

    @Query(value = "SELECT DATE(created_at) as regDate, COUNT(user_id) as regCount " +
            "FROM users " +
            "WHERE created_at >= CURRENT_DATE - 7 " +
            "GROUP BY DATE(created_at) " +
            "ORDER BY regDate ASC",
            nativeQuery = true)
    List<Object[]> getUserRegistrationsLast7Days();
}
