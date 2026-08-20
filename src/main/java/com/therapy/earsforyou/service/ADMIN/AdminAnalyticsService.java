package com.therapy.earsforyou.service.ADMIN;

import com.therapy.earsforyou.model.dtos.AdminAnalyticsResponse;
import com.therapy.earsforyou.repositories.AiTelemetryLogRepository;
import com.therapy.earsforyou.repositories.JournalEntryRepository;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminAnalyticsService {

    private final UserRepository userRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final MoodEntryRepository moodEntryRepository;
    private final AiTelemetryLogRepository aiTelemetryLogRepository;

    private static final Logger log = LoggerFactory.getLogger(AdminAnalyticsService.class);

    public AdminAnalyticsResponse getDashboardAnalytics() {

        // 1. Generate the last 7 days as labels (e.g., "Jun 12")
        List<String> last7DaysLabels = new ArrayList<>();
        List<LocalDate> last7DaysDates = new ArrayList<>();
        DateTimeFormatter uiFormatter = DateTimeFormatter.ofPattern("MMM dd");

        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            last7DaysDates.add(date);
            last7DaysLabels.add(date.format(uiFormatter));
        }

        // 2. Fetch Raw Data from Repositories
        List<Object[]> rawGrowth = userRepository.getUserRegistrationsLast7Days();
        List<Object[]> rawActive = userRepository.getDailyActiveUsersLast7Days();
        List<Object[]> rawJournals = journalEntryRepository.getJournalSubmissionsLast7Days();
        List<Object[]> rawMoods = moodEntryRepository.getMoodDistribution();

        // Ensure you have this method in your AiChatLogRepository
        List<Object[]> rawAiUsage = aiTelemetryLogRepository.getAiUsageLast7Days();

        // 3. Map Time-Series Data (Fills missing days with 0 to prevent UI gaps)
        List<AdminAnalyticsResponse.TimeSeriesPoint> growthData = mapTimeSeries(last7DaysDates, uiFormatter, rawGrowth);
        List<AdminAnalyticsResponse.TimeSeriesPoint> activeUsersData = mapTimeSeries(last7DaysDates, uiFormatter, rawActive);
        List<AdminAnalyticsResponse.TimeSeriesPoint> journalData = mapTimeSeries(last7DaysDates, uiFormatter, rawJournals);
        List<AdminAnalyticsResponse.AiUsagePoint> aiData = mapAiTimeSeries(last7DaysDates, uiFormatter, rawAiUsage);

        // 4. Map Mood Data (Pie Chart)
        List<AdminAnalyticsResponse.MoodPoint> moodData = new ArrayList<>();
        if (rawMoods != null) {
            for (Object rowObj : rawMoods) {
                // Safety check: Ensure the database actually returned an array of [Mood, Count]
                if (rowObj instanceof Object[]) {
                    Object[] row = (Object[]) rowObj;

                    // Safely extract the string (defaults to "Unknown" if null)
                    String mood = row[0] != null ? String.valueOf(row[0]) : "Unknown";

                    // Safely extract the number (defaults to 0 if null)
                    long count = row[1] != null ? ((Number) row[1]).longValue() : 0L;

                    moodData.add(AdminAnalyticsResponse.MoodPoint.builder().mood(mood).count(count).build());
                }
            }
        }

        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByActiveTrue();
        long totalJournals = journalEntryRepository.count();
        long totalMoods = moodEntryRepository.getTotalMoodCount();
        log.info(">>> getTotalMoodCount() returned: {}", totalMoods);
        long totalAiChats = aiTelemetryLogRepository.count();

        // 5. Build Final Response
        return AdminAnalyticsResponse.builder()
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .journalEntries(totalJournals)
                .moodLogs(totalMoods)
                .aiChats(totalAiChats)
                .userGrowth(growthData)
                .dailyActiveUsers(activeUsersData)
                .journalStatistics(journalData)
                .moodStatistics(moodData)
                .aiUsageStatistics(aiData)
                .build();
    }

    /**
     * Helper Method: Maps standard [Date, Count] SQL results to UI points.
     * Prevents UI chart gaps if a day has 0 activity.
     */
    private List<AdminAnalyticsResponse.TimeSeriesPoint> mapTimeSeries(
            List<LocalDate> dates, DateTimeFormatter formatter, List<Object[]> rawData) {

        // Convert DB raw data into a fast lookup map: { "2026-07-03" -> 500 }
        Map<String, Long> dbMap = new HashMap<>();
        for (Object[] row : rawData) {
            dbMap.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        List<AdminAnalyticsResponse.TimeSeriesPoint> result = new ArrayList<>();
        for (LocalDate date : dates) {
            String sqlDate = date.toString(); // "YYYY-MM-DD"
            String uiLabel = date.format(formatter); // "Jul 03"
            long count = dbMap.getOrDefault(sqlDate, 0L);

            result.add(AdminAnalyticsResponse.TimeSeriesPoint.builder()
                    .date(uiLabel)
                    .count(count)
                    .build());
        }
        return result;
    }

    /**
     * Helper Method: Specialized mapping for the Dual-Line AI Chart [Date, Total, Success]
     */
    private List<AdminAnalyticsResponse.AiUsagePoint> mapAiTimeSeries(
            List<LocalDate> dates, DateTimeFormatter formatter, List<Object[]> rawData) {

        // Lookup map: { "2026-07-03" -> [Total, Success] }
        Map<String, long[]> dbMap = new HashMap<>();
        for (Object[] row : rawData) {
            long total = ((Number) row[1]).longValue();
            long success = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            dbMap.put(String.valueOf(row[0]), new long[]{total, success});
        }

        List<AdminAnalyticsResponse.AiUsagePoint> result = new ArrayList<>();
        for (LocalDate date : dates) {
            String sqlDate = date.toString();
            String uiLabel = date.format(formatter);
            long[] counts = dbMap.getOrDefault(sqlDate, new long[]{0L, 0L});

            result.add(AdminAnalyticsResponse.AiUsagePoint.builder()
                    .date(uiLabel)
                    .requests(counts[0])
                    .successful(counts[1])
                    .build());
        }
        return result;
    }
}