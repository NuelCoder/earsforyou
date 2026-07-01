package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminProfileResponse {
    private String adminName;
    private String adminEmail;
    private Role role;
    private LocalDateTime createdAt;
}
