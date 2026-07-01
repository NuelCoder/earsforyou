package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.DashboardMetricsDTO;
import com.therapy.earsforyou.model.dtos.NotificationDashboardResponse;
import com.therapy.earsforyou.service.DASHBOARD.AdminDashboardService;
import com.therapy.earsforyou.service.DASHBOARD.NotificationDashboardService;
import com.therapy.earsforyou.service.NOTIFICATIONS.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/admins/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {
    private final AdminDashboardService adminDashboardService;
    private final NotificationDashboardService notificationDashboardService;

    @GetMapping
    public ResponseEntity<DashboardMetricsDTO> getDashboardOverview(){
        DashboardMetricsDTO metrics = adminDashboardService.getPlatformMetrics();
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/exports")
    public ResponseEntity<byte[]> exportDashboard(){
        byte[] csvData = adminDashboardService.exportDashboardToCsv();

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=admin-dashboard-report.csv");
        headers.setContentType(MediaType.parseMediaType("text/csv"));

        return ResponseEntity.ok().headers(headers).body(csvData);
    }

    @GetMapping("/notifications")
    public ResponseEntity<NotificationDashboardResponse> getDashboardData() {
        return ResponseEntity.ok(notificationDashboardService.getNotificationDashboard());
    }
}
