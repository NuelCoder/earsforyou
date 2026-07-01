package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class MoodEntryResponse {
    private Long id;
    private String primaryMood;
    private Integer moodIntensity;
    private Integer stressLevel;
    private Integer energyLevel;
    private LocalDateTime createdAt;
}
