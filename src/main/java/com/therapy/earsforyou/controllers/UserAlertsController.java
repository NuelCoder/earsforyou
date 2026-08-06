package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.NotificationDTO;
import com.therapy.earsforyou.service.USER.UserAlertsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/notifications")
@RequiredArgsConstructor
public class UserAlertsController {

    private final UserAlertsService userAlertsService;

    @GetMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<NotificationDTO>> getMyNotifications(
            @RequestParam(defaultValue = "unread") String filter) {

        boolean fetchAll = filter.equalsIgnoreCase("all");
        return ResponseEntity.ok(userAlertsService.getNotifications(fetchAll));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasRole('USER')")
    // 🚨 Return a JSON Map instead of a raw Long so the frontend can read it!
    public ResponseEntity<Map<String, Long>> getUnreadCount() {
        long unread = userAlertsService.getUnreadCount();
        return ResponseEntity.ok(Map.of("unreadCount", unread));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Map<String, String>> markAsRead(@PathVariable Long id) {
        userAlertsService.markAsRead(id);
        return ResponseEntity.ok(Map.of("message", "Notification marked as read."));
    }
}