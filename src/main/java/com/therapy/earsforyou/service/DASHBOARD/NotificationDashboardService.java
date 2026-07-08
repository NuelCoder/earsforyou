package com.therapy.earsforyou.service.DASHBOARD;

import com.therapy.earsforyou.enums.TargetSegment;
import com.therapy.earsforyou.model.dtos.BroadcastEventDTO;
import com.therapy.earsforyou.model.dtos.NotificationDashboardResponse;
import com.therapy.earsforyou.model.entities.Notification;
import com.therapy.earsforyou.model.entities.SystemAuditLogs;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.repositories.SystemAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationDashboardService {
    private final NotificationRepository notificationRepository;
    private final KafkaTemplate<String, BroadcastEventDTO> kafkaTemplate;
    private final SystemAuditLogRepository systemAuditLogRepository;

    private static Logger log = LoggerFactory.getLogger(NotificationDashboardService.class);

    @Cacheable(value = "notification_dashboard")
    public NotificationDashboardResponse getNotificationDashboard() {

        // 1. Fetch the history of all sent broadcasts
        List<SystemAuditLogs> rawHistory = systemAuditLogRepository.findAll().stream()
                .filter(log -> "Initiated Platform Broadcast".equals(log.getAction()))
                .collect(Collectors.toList());

        // 2. Map them for the UI table
        List<NotificationDashboardResponse.NotificationItem> tableItems = rawHistory.stream()
                .map(this::mapToTableItem)
                .collect(Collectors.toList());

        // 3. Calculate metrics for the summary cards
        long total = rawHistory.size();
        long allUsersCount = rawHistory.stream()
                .filter(log -> "Segment: ALL_USERS".equals(log.getTarget()))
                .count();
        long reEngagementCount = rawHistory.stream()
                .filter(log -> "Segment: RE_ENGAGEMENT".equals(log.getTarget()))
                .count();

        // 4. Return the complete dashboard package
        return NotificationDashboardResponse.builder()
                .totalSent(total)
                .toAllUsers(allUsersCount)
                .reEngagement(reEngagementCount)
                .notifications(tableItems)
                .build();
    }

    @CacheEvict(value = "notification_dashboard", allEntries = true)
    public void triggerBroadcast(String title, String message, TargetSegment segment) {

        Notification adminRecord = Notification.builder()
                .title(title)
                .message(message)
                .targetSegment(segment)
                .build();
        notificationRepository.save(adminRecord);

        BroadcastEventDTO payload = new BroadcastEventDTO(title, message, segment);
        kafkaTemplate.send("system-broadcast-topic", payload);

        log.info("📢 Broadcast event dispatched to Kafka for segment: {}", segment);
    }

    private NotificationDashboardResponse.NotificationItem mapToTableItem(SystemAuditLogs auditLog) {
        String rawTarget = auditLog.getTarget();
        String cleanSegment = (rawTarget != null) ? rawTarget.replace("Segment: ", "") : "UNKNOWN";

        return NotificationDashboardResponse.NotificationItem.builder()
                .formattedId(String.format("notif_%03d", auditLog.getId()))
                .title("Broadcast Event")
                .message("Sent by: " + auditLog.getAdminEmail())
                .segment(cleanSegment)
                .sentAt(auditLog.getTimestamp())
                .build();
    }
}


