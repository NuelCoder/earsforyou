package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.NotificationSettingsDTO;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.service.NOTIFICATIONS.UserNotificationSettingsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("api/v1/users")
@RequiredArgsConstructor
public class UserNotificationSettingsController {
    private final NotificationRepository notificationRepository;
    private final UserNotificationSettingsService userNotificationSettingsService;

    @GetMapping("/notifications/settings")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<NotificationSettingsDTO> getSettings() {
        return ResponseEntity.ok(userNotificationSettingsService.getUserSettings());
    }

    @PutMapping("/notifications/settings")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<NotificationSettingsDTO> updateSettings(@RequestBody NotificationSettingsDTO request) {
        return ResponseEntity.ok(userNotificationSettingsService.updateUserSettings(request));
    }

    @GetMapping("/ping")
    public ResponseEntity<Map<String, String>> pingSession() {
        return ResponseEntity.ok(Map.of("message", "Session refreshed successfully."));
    }
}
