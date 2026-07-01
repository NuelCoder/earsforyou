package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.EmploymentStatus;
import com.therapy.earsforyou.enums.Generation;
import com.therapy.earsforyou.enums.MaritalStatus;
import com.therapy.earsforyou.enums.Role;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class UserProfileResponse {
    private Long userId;
    private String name;
    private String email;
    private String gender;
    private String country;
    private LocalDate dateOfBirth;
    private Generation generation;
    private MaritalStatus maritalStatus;
    private EmploymentStatus employmentStatus;
    private Role role;
    private LocalDateTime createdAt;
}
