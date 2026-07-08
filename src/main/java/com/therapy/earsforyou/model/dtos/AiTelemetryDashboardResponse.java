package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.ProviderStatus;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AiTelemetryDashboardResponse {
    private long totalRequests;
    private long successfulRequests;
    private long failedRequests;
    private double averageLatencyMs;
    private ProviderStatus providerStatus;

    private List<AiTimelinePoint> requestTimeline;

    @Data
    @Builder
    public static class AiTimelinePoint {
        private String date; // e.g., "Jun 15"
        private long totalRequests;
        private long successfulRequests;
        private long failedRequests;
    }
}
