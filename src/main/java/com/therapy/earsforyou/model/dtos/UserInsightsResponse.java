package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class UserInsightsResponse {
    private List<DailyInsightPoint> weeklyTrends;

    // The dynamic text that populates the "Personal Insights" section at the bottom
    private String personalInsight;

    /**
     * Represents a single day on the X-Axis of the charts
     */
    @Data
    @Builder
    public static class DailyInsightPoint {
        private String date;
        private Integer mood;
        private Integer stress;
        private Integer energy;
    }
}
