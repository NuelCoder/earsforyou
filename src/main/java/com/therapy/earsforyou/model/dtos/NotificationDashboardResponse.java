package com.therapy.earsforyou.model.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotificationDashboardResponse {
    private long totalSent;
    private long toAllUsers;
    private long reEngagement;

    private List<NotificationItem> notifications;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class NotificationItem {
        private String formattedId;
        private String title;
        private String message;
        private String segment;
        private LocalDateTime sentAt;
    }
}
