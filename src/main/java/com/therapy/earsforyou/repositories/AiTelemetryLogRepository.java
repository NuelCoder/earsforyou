package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.enums.RequestStatus;
import com.therapy.earsforyou.model.entities.AiTelemetryLogs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;


import java.util.List;

public interface AiTelemetryLogRepository extends JpaRepository<AiTelemetryLogs, Long> {
    // Used to populate the "Successful Requests" and "Failed Requests" dashboard cards
    long countByStatus(RequestStatus status);

    // Calculates the average latency of successful AI generations directly in PostgreSQL
    @Query("SELECT AVG(t.latencyMs) FROM AiTelemetryLogs t WHERE t.status = ?1")
    Double getAverageLatency(RequestStatus status);

    @Query(value = "SELECT DATE(timestamp) as logDate, " +
            "COUNT(id) as totalRequests, " +
            "SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END) as successfulRequests " + // <--- FIXED SQL HERE!
            "FROM ai_telemetry_logs " +
            "WHERE timestamp >= CURRENT_DATE - 7 " +
            "GROUP BY DATE(timestamp) " +
            "ORDER BY logDate ASC",
            nativeQuery = true)
    List<Object[]> getAiUsageLast7Days();
}
