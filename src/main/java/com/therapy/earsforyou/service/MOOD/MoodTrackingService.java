package com.therapy.earsforyou.service.MOOD;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.MoodEntryRequest;
import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RequiredArgsConstructor
@Service
public class MoodTrackingService {
    private final MoodEntryRepository moodEntryRepository;
    private final UserRepository userRepository;
    private final Logger log = LoggerFactory.getLogger(MoodTrackingService.class);

    @Transactional
    @CacheEvict(value = "user_dashboard", key = "#email")
    public MoodEntry logMood(String email, MoodEntryRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        MoodEntry newEntry = MoodEntry.builder()
                .user(user)
                .primaryMood(request.getPrimaryMood())
                .moodIntensity(request.getMoodIntensity())
                .stressLevel(request.getStressLevel())
                .energyLevel(request.getEnergyLevel())
                .build();

        MoodEntry savedEntry = moodEntryRepository.save(newEntry);
        log.info("Mood logged successfully for user: {}", email);

        return savedEntry;
    }

    public List<MoodEntry> getWeeklyAnalytics(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        // Calculate exactly 7 days ago from right now
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);

        return moodEntryRepository.findUserAnalyticsForTimeframe(user, sevenDaysAgo);
    }

    public int calculateCurrentStreak(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        List<MoodEntry> history = moodEntryRepository.findAllByUserOrderByCreatedAtDesc(user);

        if (history.isEmpty()) {
            return 0;
        }

        int streak = 0;
        LocalDate today = LocalDate.now();
        LocalDate targetDate = today;
        LocalDate lastProcessedDate = null;

        for (MoodEntry entry : history) {
            LocalDate entryDate = entry.getCreatedAt().toLocalDate();

            // Skip duplicates: If the user logged 3 moods in one day, we only count the day once
            if (entryDate.equals(lastProcessedDate)) {
                continue;
            }

            if (entryDate.equals(targetDate)) {
                // Perfect match! They logged on the expected day.
                streak++;
                lastProcessedDate = entryDate;
                targetDate = targetDate.minusDays(1); // Now look for yesterday

            } else if (streak == 0 && entryDate.equals(today.minusDays(1))) {
                // THE GRACE PERIOD: They haven't logged today yet, but they logged yesterday!
                // We start counting the streak from yesterday instead.
                streak++;
                lastProcessedDate = entryDate;
                targetDate = today.minusDays(2); // Now look for the day before yesterday

            } else {
                // The gap between the target date and the entry date means the streak is officially broken.
                break;
            }
        }

        return streak;
    }
}
