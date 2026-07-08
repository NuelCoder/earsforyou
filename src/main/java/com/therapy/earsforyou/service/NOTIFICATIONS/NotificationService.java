package com.therapy.earsforyou.service.NOTIFICATIONS;

import com.therapy.earsforyou.model.dtos.BroadcastEventDTO;
import com.therapy.earsforyou.model.entities.Notification;
import com.therapy.earsforyou.model.entities.SystemAuditLogs;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.repositories.SystemAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private static Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final KafkaTemplate<String, BroadcastEventDTO> kafkaTemplate;
    private final SystemAuditLogRepository  systemAuditLogRepository;

    public void triggerBroadcast(BroadcastEventDTO request, String adminEmail) {

        //Fire the event to Kafka and immediately return to the UI
        BroadcastEventDTO payload = new BroadcastEventDTO(
                request.getTitle(),
                request.getMessage(),
                request.getSegment()
        );
        kafkaTemplate.send("system-broadcast-topic", payload);

        logAdminAction(adminEmail, "Initiated Platform Broadcast", "Segment: " + payload.getSegment());
        log.info("📢 Broadcast event dispatched to Kafka for segment: {}", payload.getSegment());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void logAdminAction(String adminEmail, String action, String target) {
        SystemAuditLogs log = SystemAuditLogs.builder()
                .adminEmail(adminEmail)
                .action(action)
                .target(target)
                .build();
        systemAuditLogRepository.save(log);
    }

}
