package com.therapy.earsforyou.service.DASHBOARD;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.dtos.DashboardMetricsDTO; // <--- ADDED
import com.therapy.earsforyou.repositories.AiTelemetryLogRepository;
import com.therapy.earsforyou.repositories.ChatMessageRepository; // <--- ADDED
import com.therapy.earsforyou.repositories.JournalEntryRepository;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable; // <--- ADDED
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final MoodEntryRepository moodEntryRepository;
    private final AiTelemetryLogRepository aiTelemetryLogRepository;
    private final ChatMessageRepository chatMessageRepository; // <--- ADDED

    @Cacheable(value = "admin_main_dashboard")
    public DashboardMetricsDTO getMainDashboard() {

        // 1. Generate the last 7 days as labels (e.g., "Jun 12") to perfectly match the UI x-axis
        List<LocalDate> last7DaysDates = new ArrayList<>();
        DateTimeFormatter uiFormatter = DateTimeFormatter.ofPattern("MMM dd");

        for (int i = 6; i >= 0; i--) {
            last7DaysDates.add(LocalDate.now().minusDays(i));
        }

        // 2. Fetch Top-Level Metrics for the summary cards
        long totalUsers = userRepository.countByRole(Role.USER);
        long activeUsers = userRepository.countBySuspendedFalseAndRole(Role.USER);
        long totalJournals = journalEntryRepository.count();
        long totalAiChats = aiTelemetryLogRepository.count();

        // 3. Fetch Raw Chart Data from the Native SQL Queries we built earlier
        List<Object[]> rawGrowth = userRepository.getUserRegistrationsLast7Days();
        List<Object[]> rawAiUsage = aiTelemetryLogRepository.getAiUsageLast7Days();
        List<Object[]> rawJournals = journalEntryRepository.getJournalSubmissionsLast7Days();
        List<Object[]> rawMoods = moodEntryRepository.getMoodDistribution();

        // 4. Map Time-Series Data (This guarantees no gaps in the UI charts if a day has 0 activity)
        List<DashboardMetricsDTO.TimeSeriesPoint> growthData = mapTimeSeries(last7DaysDates, uiFormatter, rawGrowth);
        List<DashboardMetricsDTO.TimeSeriesPoint> journalData = mapTimeSeries(last7DaysDates, uiFormatter, rawJournals);
        List<DashboardMetricsDTO.AiUsagePoint> aiData = mapAiTimeSeries(last7DaysDates, uiFormatter, rawAiUsage);

        // 5. Map Mood Data
        List<DashboardMetricsDTO.MoodPoint> moodData = new ArrayList<>();
        for (Object[] row : rawMoods) {
            String mood = String.valueOf(row[0]);
            long count = ((Number) row[1]).longValue();
            moodData.add(DashboardMetricsDTO.MoodPoint.builder().mood(mood).count(count).build());
        }

        // 6. Build Final Response matching the Vercel fields
        return DashboardMetricsDTO.builder()
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .journalEntries(totalJournals)
                .aiChats(totalAiChats)
                .userGrowth(growthData)
                .moodStatistics(moodData)
                .aiUsageStatistics(aiData)
                .journalStatistics(journalData)
                .build();
    }

    /**
     * Helper Method: Maps standard [Date, Count] SQL results to UI points.
     */
    private List<DashboardMetricsDTO.TimeSeriesPoint> mapTimeSeries(
            List<LocalDate> dates, DateTimeFormatter formatter, List<Object[]> rawData) {

        Map<String, Long> dbMap = new HashMap<>();
        for (Object[] row : rawData) {
            dbMap.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        List<DashboardMetricsDTO.TimeSeriesPoint> result = new ArrayList<>();
        for (LocalDate date : dates) {
            String sqlDate = date.toString();
            String uiLabel = date.format(formatter);
            long count = dbMap.getOrDefault(sqlDate, 0L);

            result.add(DashboardMetricsDTO.TimeSeriesPoint.builder()
                    .date(uiLabel)
                    .count(count)
                    .build());
        }
        return result;
    }

    private List<DashboardMetricsDTO.AiUsagePoint> mapAiTimeSeries(
            List<LocalDate> dates, DateTimeFormatter formatter, List<Object[]> rawData) {

        Map<String, long[]> dbMap = new HashMap<>();
        for (Object[] row : rawData) {
            long total = ((Number) row[1]).longValue();
            long success = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            dbMap.put(String.valueOf(row[0]), new long[]{total, success});
        }

        List<DashboardMetricsDTO.AiUsagePoint> result = new ArrayList<>();
        for (LocalDate date : dates) {
            String sqlDate = date.toString();
            String uiLabel = date.format(formatter);
            long[] counts = dbMap.getOrDefault(sqlDate, new long[]{0L, 0L});

            result.add(DashboardMetricsDTO.AiUsagePoint.builder()
                    .date(uiLabel)
                    .requests(counts[0])
                    .successful(counts[1])
                    .build());
        }
        return result;
    }

    // --- MERGED CSV & CACHE METRICS ---

    @Cacheable(value = "admin_platform_metrics")
    public DashboardMetricsDTO getPlatformMetrics(){
        return DashboardMetricsDTO.builder()
                .totalUsers(userRepository.count())
                .activeUsers(userRepository.countBySuspendedFalseAndRole(Role.USER))
                .journalEntries(journalEntryRepository.count())
                .moodLogs(moodEntryRepository.count())
                .aiChats(chatMessageRepository.countByRole(Role.USER))
                .build();
    }

    public byte[] exportDashboardToCsv(){
        DashboardMetricsDTO dashboardMetricsDTO = getPlatformMetrics();

        // Using a StringBuilder to manually construct the CSV string
        StringBuilder csvBuilder = new StringBuilder();

        // Define CSV Headers
        csvBuilder.append("Metric,Value\n");

        //Append Data Rows
        csvBuilder.append("Total Users,").append(dashboardMetricsDTO.getTotalUsers()).append("\n");
        csvBuilder.append("Active Users,").append(dashboardMetricsDTO.getActiveUsers()).append("\n");
        csvBuilder.append("Journal Entries,").append(dashboardMetricsDTO.getJournalEntries()).append("\n");
        csvBuilder.append("Mood Logs,").append(dashboardMetricsDTO.getMoodLogs()).append("\n");
        csvBuilder.append("AI Chats,").append(dashboardMetricsDTO.getAiChats()).append("\n");

        // Convert the final string to a byte array for HTTP transmission
        return csvBuilder.toString().getBytes();
    }
}