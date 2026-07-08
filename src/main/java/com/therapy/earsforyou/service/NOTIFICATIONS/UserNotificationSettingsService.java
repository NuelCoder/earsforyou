package com.therapy.earsforyou.service.NOTIFICATIONS;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.NotificationSettingsDTO;
import com.therapy.earsforyou.model.entities.NotificationSettings;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.NotificationSettingsRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class UserNotificationSettingsService {

    private final UserRepository userRepository;
    private final NotificationSettingsRepository notificationSettingsRepository;

    public NotificationSettingsDTO getUserSettings() {
        User user = getAuthenticatedUser();

        // Fetch settings, or generate default settings if the user hasn't configured them yet
        NotificationSettings settings = notificationSettingsRepository.findByUser(user)
                .orElseGet(() -> createDefaultSettings(user));

        return mapToDTO(settings);
    }

    public NotificationSettingsDTO updateUserSettings(NotificationSettingsDTO request) {
        User user = getAuthenticatedUser();

        NotificationSettings settings = notificationSettingsRepository.findByUser(user)
                .orElseGet(() -> createDefaultSettings(user));

        // Apply the new toggle states from the frontend
        if (request.getPushNotifications() != null) {
            settings.setPushNotifications(request.getPushNotifications());
        }
        if (request.getEmailNotifications() != null) {
            settings.setEmailNotifications(request.getEmailNotifications());
        }
        if (request.getMoodReminders() != null) {
            settings.setMoodReminders(request.getMoodReminders());
        }
        if (request.getMoodReminderTime() != null) {
            settings.setMoodReminderTime(request.getMoodReminderTime());
        }
        if (request.getJournalReminders() != null) {
            settings.setJournalReminders(request.getJournalReminders());
        }
        if (request.getTherapySessionReminders() != null) {
            settings.setTherapySessionReminders(request.getTherapySessionReminders());
        }
        if (request.getCommunityActivity() != null) {
            settings.setCommunityActivity(request.getCommunityActivity());
        }
        // Save and return
        NotificationSettings savedSettings = notificationSettingsRepository.save(settings);
        return mapToDTO(savedSettings);
    }

    private NotificationSettings createDefaultSettings(User user) {
        NotificationSettings defaultSettings = NotificationSettings.builder()
                .user(user)
                .pushNotifications(true)
                .emailNotifications(true)
                .moodReminders(true)
                .moodReminderTime(LocalTime.of(9, 0)) // Default to 9:00 AM as shown in the UI
                .journalReminders(false)
                .therapySessionReminders(true)
                .communityActivity(false)
                .build();

        return notificationSettingsRepository.save(defaultSettings);
    }

    private User getAuthenticatedUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("Authenticated user not found."));
    }

    private NotificationSettingsDTO mapToDTO(NotificationSettings settings) {
        return NotificationSettingsDTO.builder()
                .pushNotifications(settings.isPushNotifications())
                .emailNotifications(settings.isEmailNotifications())
                .moodReminders(settings.isMoodReminders())
                .moodReminderTime(settings.getMoodReminderTime())
                .journalReminders(settings.isJournalReminders())
                .therapySessionReminders(settings.isTherapySessionReminders())
                .communityActivity(settings.isCommunityActivity())
                .build();
    }
}