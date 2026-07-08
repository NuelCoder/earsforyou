package com.therapy.earsforyou.service.USER;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.UserInsightsResponse;
import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserInsightsService {

    private final UserRepository userRepository;
    private final MoodEntryRepository moodEntryRepository;

    public UserInsightsResponse getWeeklyInsights() {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        // 2. Fetch the Raw Data (Your existing logic!)
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);
        List<MoodEntry> rawEntries = moodEntryRepository.findUserAnalyticsForTimeframe(user, sevenDaysAgo);

        // 3. Process the data for the Charts
        List<UserInsightsResponse.DailyInsightPoint> chartData = processChartData(rawEntries);

        // 4. Generate the AI/Rules-Based Text Insight
        String personalText = generatePersonalInsight(rawEntries);

        // 5. Return the payload
        return UserInsightsResponse.builder()
                .weeklyTrends(chartData)
                .personalInsight(personalText)
                .build();
    }

    /**
     * Groups multiple logs from the same day and averages them so the frontend charts render cleanly.
     */
    private List<UserInsightsResponse.DailyInsightPoint> processChartData(List<MoodEntry> entries) {
        if (entries == null || entries.isEmpty()) return new ArrayList<>();

        DateTimeFormatter uiFormatter = DateTimeFormatter.ofPattern("MMM d"); // e.g., "Jul 2"

        // Group entries by their Date string
        Map<String, List<MoodEntry>> entriesByDate = entries.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCreatedAt().toLocalDate().format(uiFormatter),
                        LinkedHashMap::new, // Keeps the chronological order!
                        Collectors.toList()
                ));

        List<UserInsightsResponse.DailyInsightPoint> processedData = new ArrayList<>();

        for (Map.Entry<String, List<MoodEntry>> day : entriesByDate.entrySet()) {
            List<MoodEntry> dailyLogs = day.getValue();

            // Calculate daily averages to prevent chart overlapping
            int avgMood = (int) dailyLogs.stream().mapToInt(MoodEntry::getMoodIntensity).average().orElse(0);
            int avgStress = (int) dailyLogs.stream().mapToInt(MoodEntry::getStressLevel).average().orElse(0);
            int avgEnergy = (int) dailyLogs.stream().mapToInt(MoodEntry::getEnergyLevel).average().orElse(0);

            processedData.add(UserInsightsResponse.DailyInsightPoint.builder()
                    .date(day.getKey())
                    .mood(avgMood)
                    .stress(avgStress)
                    .energy(avgEnergy)
                    .build());
        }

        return processedData;
    }

    /**
     * Analyzes the weekly data to provide a supportive, actionable insight.
     */
    private String generatePersonalInsight(List<MoodEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return "Log your mood for a few days to unlock your personal insights!";
        }

        double avgStress = entries.stream().mapToInt(MoodEntry::getStressLevel).average().orElse(0);
        double avgEnergy = entries.stream().mapToInt(MoodEntry::getEnergyLevel).average().orElse(0);

        if (avgStress > 7.0) {
            return "Your stress levels have been running a bit high this week. Remember that it is okay to step back and prioritize rest. Consider trying a quick breathing exercise from the Support tab.";
        } else if (avgEnergy < 4.0) {
            return "Your energy levels are tracking lower than usual. Make sure you are staying hydrated, getting enough sleep, and being gentle with yourself today.";
        } else if (avgStress < 4.0 && avgEnergy > 6.0) {
            return "You are maintaining a wonderful balance of energy and calm this week! This is a great time to tackle projects or enjoy your favorite hobbies.";
        } else {
            return "Your emotional patterns are relatively stable this week. Keep up the consistent check-ins—awareness is the first step to wellness.";
        }
    }
}