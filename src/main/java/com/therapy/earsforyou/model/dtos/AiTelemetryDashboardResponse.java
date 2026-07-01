package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.ProviderStatus;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AiTelemetryDashboardResponse {
    private long totalRequests;

    private long successfulRequests;

    private long failedRequests;

    private double averageLatencyMs;

    private ProviderStatus providerStatus;
}
