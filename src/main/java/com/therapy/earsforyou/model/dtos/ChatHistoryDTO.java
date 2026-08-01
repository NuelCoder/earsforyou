package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ChatHistoryDTO {
    private String content;
    private String role;
    private LocalDateTime timestamp;
}
