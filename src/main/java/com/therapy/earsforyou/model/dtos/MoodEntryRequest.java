package com.therapy.earsforyou.model.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class MoodEntryRequest {
    @NotBlank(message = "Primary mood cannot be blank")
    private String primaryMood;

    @NotNull
    @Min(1) @Max(10)
    private Integer moodIntensity;

    @NotNull
    @Min(1) @Max(10)
    private Integer stressLevel;

    @NotNull
    @Min(1) @Max(10)
    private Integer energyLevel;

}
