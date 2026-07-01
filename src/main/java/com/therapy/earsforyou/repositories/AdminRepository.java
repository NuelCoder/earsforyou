package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.Admin;
import com.therapy.earsforyou.model.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface AdminRepository extends JpaRepository<Admin,Long> {
    Optional<Admin> findAdminByAdminId(Long adminId);

    boolean existsByAdminEmail(String adminEmail);

    Optional<Admin> findAdminByAdminEmail(String adminEmail);

    @Query(value = "SELECT * FROM admins WHERE adminEmail = ?1", nativeQuery = true)
    Optional<Admin> findAnyByAdminEmailIncludingDeleted(String email);

    @Modifying
    @Transactional
    @Query(value = "DELETE FROM admins WHERE deleted = true AND updated_at < ?1", nativeQuery = true)
    void permanentlyDeleteExpiredAdminAccounts(LocalDateTime cutoffDate);
}
