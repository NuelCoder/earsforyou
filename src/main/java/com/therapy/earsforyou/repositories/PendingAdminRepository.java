package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.PendingAdmin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PendingAdminRepository extends JpaRepository<PendingAdmin, Long> {

    Optional<PendingAdmin> findByPendingAdminId(Long pendingAdminId);

    Optional<PendingAdmin> findByAdminEmail(String adminEmail);

    boolean existsByAdminEmail(String adminEmail);
}
