package com.therapy.earsforyou.service.TELEMETRY;

import com.therapy.earsforyou.enums.ProviderStatus;
import com.therapy.earsforyou.enums.RequestStatus;
import com.therapy.earsforyou.model.dtos.AiTelemetryDashboardResponse;
import com.therapy.earsforyou.model.entities.AiTelemetryLogs;
import com.therapy.earsforyou.repositories.AiTelemetryLogRepository;
import com.therapy.earsforyou.service.LOGOUT.LogoutService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class AiTelemetryService {
    private static Logger log = LoggerFactory.getLogger(AiTelemetryService.class);

    private final AiTelemetryLogRepository aiTelemetryLogRepository;
    private final RestTemplate restTemplate;

    // Called by ChatService after every AI generation
    public void recordAiInteraction(String modelName, long latencyMs, boolean isSuccess, String error) {
        AiTelemetryLogs record = AiTelemetryLogs.builder()
                .modelName(modelName)
                .latencyMs(latencyMs)
                .status(isSuccess ? RequestStatus.SUCCESS : RequestStatus.FAILED)
                .errorMessage(error)
                .build();

        aiTelemetryLogRepository.save(record);

    }

    // 🚨 Cached in Redis! Loads instantly for the Admin.
    @Cacheable(value = "ai_telemetry_dashboard")
    public AiTelemetryDashboardResponse getCachedMetrics() {
        long total = aiTelemetryLogRepository.count();
        long success = aiTelemetryLogRepository.countByStatus(RequestStatus.SUCCESS);
        long failed = aiTelemetryLogRepository.countByStatus(RequestStatus.FAILED);

        Double dbAvgLatency = aiTelemetryLogRepository.getAverageLatency(RequestStatus.SUCCESS);

        // 2. 🚨 Handle the null in Java safely
        double safeAvgLatency = (dbAvgLatency != null) ? dbAvgLatency : 0.0;

        return AiTelemetryDashboardResponse.builder()
                .totalRequests(total)
                .successfulRequests(success)
                .failedRequests(failed)
                .averageLatencyMs(Math.round(safeAvgLatency * 100.0) / 100.0)
                .build();
    }

    public ProviderStatus checkProviderHealth() {
        try {
            String response = restTemplate.getForObject("http://localhost:11434/", String.class);
            return (response != null) ? ProviderStatus.OPERATIONAL : ProviderStatus.OFFLINE;
        } catch (Exception e) {
            log.error("AI Provider Health Check Failed: {}", e.getMessage());
            return ProviderStatus.OFFLINE;
        }
    }
}

