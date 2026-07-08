package com.therapy.earsforyou.model.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationSettingsDTO {

    private Boolean pushNotifications;
    private Boolean emailNotifications;

    private Boolean moodReminders;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime moodReminderTime;

    private Boolean journalReminders;
    private Boolean therapySessionReminders;
    private Boolean communityActivity;
}