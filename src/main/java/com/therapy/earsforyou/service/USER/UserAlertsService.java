package com.therapy.earsforyou.service.USER;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.NotificationDTO;
import com.therapy.earsforyou.model.entities.Notification;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserAlertsService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public List<NotificationDTO> getNotifications(boolean fetchAll) {
        User user = getAuthenticatedUser();

        List<Notification> alerts;
        if (fetchAll) {
            alerts = notificationRepository.findByUserOrderByCreatedAtDesc(user);
        } else {
            alerts = notificationRepository.findByUserAndIsReadFalseOrderByCreatedAtDesc(user);
        }

        return alerts.stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    public long getUnreadCount() {
        User user = getAuthenticatedUser();
        // 🚨 FIX: Call the explicit query!
        return notificationRepository.countUnreadNotifications(user);
    }

    public void markAsRead(Long notificationId) {
        User user = getAuthenticatedUser();

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BadRequestException("Notification not found."));

        // Security check: Ensure the user actually owns this notification!
        if (!notification.getUser().getUserId().equals(user.getUserId())) {
            throw new BadRequestException("You do not have permission to modify this notification.");
        }

        notification.setRead(true);
        notificationRepository.save(notification);
    }

    private User getAuthenticatedUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));
    }

    private NotificationDTO mapToDTO(Notification notification) {
        return NotificationDTO.builder()
                .id(notification.getId())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .actionUrl(notification.getActionUrl())
                .isRead(notification.isRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}