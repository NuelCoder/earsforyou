package com.therapy.earsforyou.service.NOTIFICATIONS;

import com.therapy.earsforyou.model.entities.Notification;
import com.therapy.earsforyou.model.entities.NotificationSettings;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.repositories.NotificationSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemReminderService {

    private final Logger log = LoggerFactory.getLogger(SystemReminderService.class);
    private final NotificationSettingsRepository settingsRepository;
    private final NotificationRepository notificationRepository;

    /**
     * Cron Expression: "0 * * * * *" means "Run at the 0th second of every minute".
     */
    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void processDailyAutomatedReminders() {

        // 1. Fetch all users who have Push Notifications turned ON
        List<NotificationSettings> optedInUsers = settingsRepository.findByPushNotificationsTrue();
        List<Notification> alertsToSend = new ArrayList<>();

        for (NotificationSettings setting : optedInUsers) {
            User user = setting.getUser();

            // If user is suspended or deleted, skip them
            if (user == null || !user.isEnabled()) continue;

            // 2. Figure out what time it is RIGHT NOW in the user's specific country
            ZoneId userZone = getZoneIdFromCountry(user.getCountry());
            LocalTime userLocalTime = ZonedDateTime.now(userZone).toLocalTime().truncatedTo(ChronoUnit.MINUTES);

            // 3. CHECK MOOD REMINDERS: Does their chosen time match the current time?
            if (setting.isMoodReminders() && setting.getMoodReminderTime() != null) {
                if (setting.getMoodReminderTime().equals(userLocalTime)) {
                    alertsToSend.add(Notification.builder()
                            .user(user)
                            .title("Daily Check-in")
                            .message("How are you feeling right now? Take a moment to log your mood.")
                                    .actionUrl("/mood")
                            .isRead(false)
                            .build());
                }
            }

            // 4. CHECK JOURNAL REMINDERS: Hardcoded to 8:00 PM (20:00) local time
            if (setting.isJournalReminders()) {
                if (LocalTime.of(19, 0).equals(userLocalTime)) {
                    alertsToSend.add(Notification.builder()
                            .user(user)
                            .title("Evening Reflection")
                            .message("Take a deep breath and wrap up your day with a quick journal entry.")
                                    .actionUrl("/journal")
                            .isRead(false)
                            .build());
                }
            }
        }

        // 5. Batch save all generated notifications
        if (!alertsToSend.isEmpty()) {
            notificationRepository.saveAll(alertsToSend);
            log.info("🕒 Automated Schedule: Generated {} personal reminders.", alertsToSend.size());
        }
    }

    /**
     * Reusing our Timezone mapper from earlier to ensure absolute precision!
     */
    private ZoneId getZoneIdFromCountry(String country) {
        if (country == null || country.trim().isEmpty()) {
            return ZoneId.of("Africa/Lagos");
        }

        return switch (country.toLowerCase().trim()) {
            case "nigeria" -> ZoneId.of("Africa/Lagos");
            case "brazil", "brasil" -> ZoneId.of("America/Sao_Paulo");
            case "singapore" -> ZoneId.of("Asia/Singapore");
            case "india" -> ZoneId.of("Asia/Kolkata");
            case "united states", "usa", "us", "america" -> ZoneId.of("America/New_York");
            case "united kingdom", "uk", "great britain", "england" -> ZoneId.of("Europe/London");
            case "germany", "deutschland" -> ZoneId.of("Europe/Berlin");
            default -> ZoneId.of("Africa/Lagos");
        };
    }
}