package com.therapy.earsforyou.model.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserManagementResponseDTO {
    private long totalUsers;
    private long activeUsers;
    private long suspendedUsers;

    private List<UserProfileResponse> users;
}
