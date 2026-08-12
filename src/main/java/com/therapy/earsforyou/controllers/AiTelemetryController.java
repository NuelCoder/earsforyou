package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.enums.ProviderStatus;
import com.therapy.earsforyou.model.dtos.AiTelemetryDashboardResponse;
import com.therapy.earsforyou.service.TELEMETRY.AiTelemetryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/admins/telemetry")
@RequiredArgsConstructor
public class AiTelemetryController {
    private final AiTelemetryService aiTelemetryService;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AiTelemetryDashboardResponse> getTelemetryDashboard() {

        return ResponseEntity.ok(aiTelemetryService.getAiDashboardMetrics());
    }
}
