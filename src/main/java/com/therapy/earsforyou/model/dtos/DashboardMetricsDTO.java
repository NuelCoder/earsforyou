package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class DashboardMetricsDTO {
    private long totalUsers;
    private long activeUsers;
    private long journalEntries;
    private long moodLogs;
    private long aiChats;

    private List<TimeSeriesPoint> userGrowth;
    private List<MoodPoint> moodStatistics;
    private List<AiUsagePoint> aiUsageStatistics;
    private List<TimeSeriesPoint> journalStatistics;

    @Data
    @Builder
    public static class TimeSeriesPoint {
        private String date; // e.g., "Jun 12"
        private long count;
    }

    @Data
    @Builder
    public static class MoodPoint {
        private String mood; // e.g., "Happy", "Anxious"
        private long count;
    }

    @Data
    @Builder
    public static class AiUsagePoint {
        private String date; // e.g., "Jun 12"
        private long requests;
        private long successful;
    }
}
