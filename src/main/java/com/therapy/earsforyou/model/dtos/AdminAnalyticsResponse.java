package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class AdminAnalyticsResponse {

    private long totalUsers;
    private long activeUsers;
    private long journalEntries;
    private long moodLogs;
    private long aiChats;

    // Matched exactly to the "Field:" names in your Vercel screenshots
    private List<TimeSeriesPoint> userGrowth;
    private List<TimeSeriesPoint> dailyActiveUsers;
    private List<MoodPoint> moodStatistics;
    private List<TimeSeriesPoint> journalStatistics;
    private List<AiUsagePoint> aiUsageStatistics;

    /**
     * Standard point for Line/Bar charts (Date vs Count)
     */
    @Data
    @Builder
    public static class TimeSeriesPoint {
        private String date; // e.g., "Jun 12"
        private long count;
    }

    /**
     * Point for the Pie Chart
     */
    @Data
    @Builder
    public static class MoodPoint {
        private String mood; // e.g., "Happy", "Anxious"
        private long count;
    }

    /**
     * Specialized point for the dual-line AI chart
     */
    @Data
    @Builder
    public static class AiUsagePoint {
        private String date; // e.g., "Jun 12"
        private long requests;
        private long successful;
    }
}