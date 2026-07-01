package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DashboardMetricsDTO {
    private long totalUsers;
    private long activeUsers;
    private long journalEntries;
    private long moodLogs;
    private long aiChats;
}
