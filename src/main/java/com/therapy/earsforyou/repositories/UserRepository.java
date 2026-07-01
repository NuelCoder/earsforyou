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
}
