package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.BroadcastEventDTO;
import com.therapy.earsforyou.service.NOTIFICATIONS.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("api/v1/admins/broadcast")
@RequiredArgsConstructor
public class AdminBroadcastController {

    private final NotificationService notificationService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> sendBroadcast(@RequestBody BroadcastEventDTO request) {

        // 1. Securely extract the Admin's email from their JWT token
        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        // 2. Pass the data down to your service to save the record and fire the Kafka event
        notificationService.triggerBroadcast(
                request,
                adminEmail
        );

        // 3. Return an immediate success response to the React frontend while Kafka works in the background
        return ResponseEntity.ok(Map.of(
                "message", "Broadcast event successfully queued for delivery."
        ));
    }
}
