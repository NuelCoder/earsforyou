package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.enums.RequestStatus;
import com.therapy.earsforyou.model.entities.AiTelemetryLogs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiTelemetryLogRepository extends JpaRepository<AiTelemetryLogs, Long> {
    // Used to populate the "Successful Requests" and "Failed Requests" dashboard cards
    long countByStatus(RequestStatus status);

    // Calculates the average latency of successful AI generations directly in PostgreSQL
    @Query("SELECT AVG(t.latencyMs) FROM AiTelemetryLogs t WHERE t.status = ?1")
    Double getAverageLatency(RequestStatus status);
}
