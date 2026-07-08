package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class NotificationDTO {
    private Long id;
    private String title;
    private String message;
    private String actionUrl;
    private boolean isRead;
    private LocalDateTime createdAt;
}
