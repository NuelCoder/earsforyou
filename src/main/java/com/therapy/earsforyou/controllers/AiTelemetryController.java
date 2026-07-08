package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.enums.ProviderStatus;
import com.therapy.earsforyou.model.dtos.AiTelemetryDashboardResponse;
import com.therapy.earsforyou.service.TELEMETRY.AiTelemetryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/admins/telemetry")
@RequiredArgsConstructor
public class AiTelemetryController {
    private final AiTelemetryService aiTelemetryService;

    @GetMapping
    public ResponseEntity<AiTelemetryDashboardResponse> getTelemetryDashboard() {

        // 1. Instantly fetches the heavy metrics from Redis RAM
        AiTelemetryDashboardResponse response = aiTelemetryService.getAiDashboardMetrics();

        // 2. Performs a live, real-time ping to the AI server
        ProviderStatus liveStatus = aiTelemetryService.checkProviderHealth();

        response.setProviderStatus(liveStatus);

        return ResponseEntity.ok(response);
    }
}
