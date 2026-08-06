package com.therapy.earsforyou.service.DASHBOARD;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.UserDashboardResponse;
import com.therapy.earsforyou.model.dtos.MoodEntryResponse;
import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import com.therapy.earsforyou.service.AFFIRMATION.AffirmationService;
import com.therapy.earsforyou.service.MOOD.MoodTrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;


@Service
@RequiredArgsConstructor
public class UserDashboardService {
    private final UserRepository userRepository;
    private final MoodEntryRepository moodEntryRepository;
    private final MoodTrackingService moodTrackingService;
    private final AffirmationService affirmationService;

    public UserDashboardResponse getDashboardData(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        String greeting = generateDynamicGreeting(user.getName(), user.getCountry());

        int streak = moodTrackingService.calculateCurrentStreak(email);

        MoodEntry rawLatestMood = moodEntryRepository.findFirstByUserOrderByCreatedAtDesc(user);

        boolean loggedToday = false;
        ZoneId userZone = getZoneIdFromCountry(user.getCountry());

        MoodEntryResponse cleanMood = null;
        if (rawLatestMood != null) {
            cleanMood = MoodEntryResponse.builder()
                    .id(rawLatestMood.getId())
                    .primaryMood(rawLatestMood.getPrimaryMood())
                    .moodIntensity(rawLatestMood.getMoodIntensity())
                    .stressLevel(rawLatestMood.getStressLevel())
                    .energyLevel(rawLatestMood.getEnergyLevel())
                    .createdAt(rawLatestMood.getCreatedAt())
                    .build();

            LocalDate localToday = ZonedDateTime.now(userZone).toLocalDate();
            LocalDate logDate = rawLatestMood.getCreatedAt().atZone(userZone).toLocalDate();
            loggedToday = localToday.equals(logDate);
        }

        String dailyAffirmations = affirmationService.getDailyAffirmations();

        return UserDashboardResponse.builder()
                .greeting(greeting)
                .dailyAffirmation(dailyAffirmations)
                .currentStreak(streak)
                .latestMood(cleanMood)
                .loggedToday(loggedToday)
                .build();
    }

    private String generateDynamicGreeting(String name, String country) {
        ZoneId userZone = getZoneIdFromCountry(country);
        int hour = LocalDateTime.now().getHour();
        if (hour >= 6 && hour < 12) {
            return "Good Morning, " + name;
        } else if (hour >= 12 && hour < 17) {
            return "Good Afternoon, " + name;
        } else if (hour >= 17 && hour < 22) {
            return "Good Evening, " + name;
        } else {
            return "Time to rest, " + name;
        }
    }

    private ZoneId getZoneIdFromCountry(String country) {
        if (country == null || country.trim().isEmpty()) {
            return ZoneId.of("Africa/Lagos"); // Default fallback
        }

        return switch (country.toLowerCase().trim()) {
            case "nigeria" -> ZoneId.of("Africa/Lagos");
            case "brazil", "brasil" -> ZoneId.of("America/Sao_Paulo"); // Covers the largest population center in Brazil
            case "singapore" -> ZoneId.of("Asia/Singapore");
            case "india" -> ZoneId.of("Asia/Kolkata");
            case "united states", "usa", "us", "america" ->
                    ZoneId.of("America/New_York"); // EST as a generic US fallback
            case "united kingdom", "uk", "great britain", "england" -> ZoneId.of("Europe/London");
            case "germany", "deutschland" -> ZoneId.of("Europe/Berlin");
            default -> ZoneId.of("Africa/Lagos"); // Global fallback if they enter a country not on the list
        };
    }
}
