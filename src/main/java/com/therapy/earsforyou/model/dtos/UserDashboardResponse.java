package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserDashboardResponse {
    private String greeting;
    private String dailyAffirmation;
    private int currentStreak;
    private boolean loggedToday;
    private MoodEntryResponse latestMood;
}
