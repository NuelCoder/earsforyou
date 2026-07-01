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

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserDashboardService {
    private final UserRepository userRepository;
    private final MoodEntryRepository moodEntryRepository;
    private final MoodTrackingService moodTrackingService;
    private final AffirmationService affirmationService;

    @Cacheable(value = "user_dashboard", key = "#email")
    public UserDashboardResponse getDashboardData(String email){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        String greeting = generateDynamicGreeting(user.getName());

        int streak = moodTrackingService.calculateCurrentStreak(email);

        MoodEntry rawLatestMood = moodEntryRepository.findFirstByUserOrderByCreatedAtDesc(user);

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
        }

        String dailyAffirmations = affirmationService.getDailyAffirmations();

        return UserDashboardResponse.builder()
                .greeting(greeting)
                .dailyAffirmation(dailyAffirmations)
                .currentStreak(streak)
                .latestMood(cleanMood) // Pass the clean DTO here
                .build();
    }

    private String generateDynamicGreeting(String name){
        int hour = LocalDateTime.now().getHour();
        if (hour >= 6 && hour < 12){
            return "Good Morning, " + name;
        } else if (hour >= 12 && hour < 17) {
            return "Good Afternoon, " + name;
        } else if (hour >= 17 && hour < 22) {
            return "Good Evening, " + name;
        }
        else {
            return "Time to rest, " + name;
        }
    }
}
