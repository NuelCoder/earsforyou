package com.therapy.earsforyou.service.TELEMETRY;

import com.therapy.earsforyou.enums.ProviderStatus;
import com.therapy.earsforyou.enums.RequestStatus;
import com.therapy.earsforyou.model.dtos.AiTelemetryDashboardResponse;
import com.therapy.earsforyou.model.entities.AiTelemetryLogs;
import com.therapy.earsforyou.repositories.AiTelemetryLogRepository;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiTelemetryService {
    private static final Logger log = LoggerFactory.getLogger(AiTelemetryService.class);

    private final AiTelemetryLogRepository aiTelemetryLogRepository;
    private final SystemConfigurationService configService;
    private final RestClient restClient = RestClient.create();

    // 🚨 REPLACED: Hugging Face URL with Groq API Key
    @Value("${groq.api.key:}")
    private String groqApiKey;

    private ProviderStatus liveProviderStatus = ProviderStatus.OPERATIONAL;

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

    public AiTelemetryDashboardResponse getAiDashboardMetrics() {
        // 1. Top-Level Metrics
        long total = aiTelemetryLogRepository.count();
        long success = aiTelemetryLogRepository.countByStatus(RequestStatus.SUCCESS);
        long failed = total - success;
        Double avgLatency = aiTelemetryLogRepository.getAverageLatency(RequestStatus.SUCCESS);

        // 2. Dynamic Status (Reads the global 'enable_ai_chat' kill-switch)
        boolean isAiEnabled = Boolean.parseBoolean(configService.getSetting("enable_ai_chat", "true"));
        ProviderStatus status = (isAiEnabled && (liveProviderStatus == ProviderStatus.OPERATIONAL))
                ? ProviderStatus.OPERATIONAL : ProviderStatus.OFFLINE;

        // 3. Generate Timeline Chart Data (Last 7 days)
        List<LocalDate> last7Days = new ArrayList<>();
        for (int i = 6; i >= 0; i--) last7Days.add(LocalDate.now().minusDays(i));

        List<Object[]> rawUsage = aiTelemetryLogRepository.getAiUsageLast7Days();
        List<AiTelemetryDashboardResponse.AiTimelinePoint> timeline = mapAiTimeline(last7Days, rawUsage);

        return AiTelemetryDashboardResponse.builder()
                .providerStatus(status)
                .totalRequests(total)
                .successfulRequests(success)
                .failedRequests(failed)
                .averageLatencyMs(avgLatency != null ? Math.round(avgLatency) : 0L)
                .requestTimeline(timeline)
                .build();
    }

    private List<AiTelemetryDashboardResponse.AiTimelinePoint> mapAiTimeline(List<LocalDate> dates, List<Object[]> rawData) {
        Map<String, long[]> dbMap = new HashMap<>();
        for (Object[] row : rawData) {
            dbMap.put(String.valueOf(row[0]), new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }

        List<AiTelemetryDashboardResponse.AiTimelinePoint> result = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd");

        for (LocalDate date : dates) {
            long[] counts = dbMap.getOrDefault(date.toString(), new long[]{0L, 0L});
            result.add(AiTelemetryDashboardResponse.AiTimelinePoint.builder()
                    .date(date.format(formatter))
                    .totalRequests(counts[0])
                    .successfulRequests(counts[1])
                    .failedRequests(counts[0] - counts[1])
                    .build());
        }
        return result;
    }

    @Scheduled(fixedRate = 180000) // Runs every 3 minutes
    public void backgroundProviderHealthCheck() {
        if (groqApiKey == null || groqApiKey.isBlank()) {
            liveProviderStatus = ProviderStatus.OFFLINE;
            return;
        }

        try {
            // 🚨 REPLACED: Groq's health check equivalent is the /models list endpoint
            restClient.get()
                    .uri("https://api.groq.com/openai/v1/models")
                    .header("Authorization", "Bearer " + groqApiKey)
                    .retrieve()
                    .toBodilessEntity(); // Verifies a 200 OK without downloading the full JSON body

            liveProviderStatus = ProviderStatus.OPERATIONAL;

        } catch (Exception e) {
            log.warn("Silently caught AI Provider health check failure: {}", e.getMessage());
            liveProviderStatus = ProviderStatus.OFFLINE;
        }
    }
}