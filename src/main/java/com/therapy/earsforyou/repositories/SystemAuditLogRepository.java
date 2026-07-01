package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.SystemAuditLogs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SystemAuditLogRepository extends JpaRepository<SystemAuditLogs, Long> {
    List<SystemAuditLogs> findTop50ByOrderByTimestampDesc();
}
