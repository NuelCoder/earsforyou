package com.therapy.earsforyou.service.NOTIFICATIONS;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.dtos.BroadcastEventDTO;
import com.therapy.earsforyou.model.entities.NotificationSettings;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.model.entities.Notification;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationConsumerService {
    private final Logger log = LoggerFactory.getLogger(NotificationConsumerService.class);
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    @KafkaListener(topics = "system-broadcast-topic", groupId = "notification-group")
    @Transactional
    public void consumeBroadcastEvent(BroadcastEventDTO payload) {
        log.info("📥 Received broadcast event: {}", payload.getTitle());

        if ("RE_ENGAGEMENT".equals(payload.getSegment().name())) {
            distributeReEngagementAlert(payload.getTitle(), payload.getMessage());
        }
        else if ("ALL_USERS".equals(payload.getSegment().name()) || "SYSTEM_MAINTENANCE".equals(payload.getSegment().name())) {
            distributeToAllActiveUsers(payload.getTitle(), payload.getMessage());
        }
    }

    @Transactional
    private void distributeReEngagementAlert(String title, String message) {
        // 1. Find the inactive users
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<User> inactiveUsers = userRepository.findByLastActiveAtBeforeAndSuspendedFalse(cutoff);

        if (inactiveUsers.isEmpty()) {
            log.info("No inactive users found for re-engagement.");
            return;
        }

        List<Notification> alerts = inactiveUsers.stream()
                .map(user -> Notification.builder()
                        .user(user)
                        .title(title)
                        .message(message)
                        .isRead(false)
                        .build())
                .collect(Collectors.toList());

        // 3. Batch save to the database
        notificationRepository.saveAll(alerts);
        log.info("✅ Batch inserted {} notifications into user accounts.", alerts.size());
    }

    @Transactional
    protected void distributeToAllActiveUsers(String title, String message) {
        int pageSize = 1000; // Process 1,000 users at a time
        int pageNumber = 0;
        Page<User> userPage;

        log.info("🚀 Starting platform-wide notification broadcast...");

        do {
            userPage = userRepository.findByRoleAndSuspendedFalse(Role.USER, PageRequest.of(pageNumber, pageSize));

            // Create the notification objects
            List<Notification> alerts = userPage.getContent().stream()
                    .filter(this::userAllowsPushNotifications)
                    .map(user -> Notification.builder()
                            .user(user)
                            .title(title)
                            .message(message)
                            .isRead(false)
                            .build())
                    .collect(Collectors.toList());

            if (!alerts.isEmpty()) {
                notificationRepository.saveAll(alerts);
            }

            log.info("Processed chunk {}: {} notifications saved.", pageNumber + 1, alerts.size());
            pageNumber++;
        } while (userPage.hasNext());

        log.info("✅ Platform-wide broadcast completed successfully.");
    }

    private boolean userAllowsPushNotifications(User user) {
        NotificationSettings settings = user.getNotificationSettings();

        // If settings are null (they haven't configured them yet), our platform default is TRUE.
        if (settings == null) {
            return true;
        }

        // Otherwise, strictly respect their choice!
        return settings.isPushNotifications();
    }
}
