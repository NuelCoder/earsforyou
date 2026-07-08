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

    private List<UserDetails> users;
    private int currentPage;
    private int totalPages;
    private long totalItems;

    @Data
    @Builder
    public static class UserDetails {
        private String id;
        private String name;
        private String email;
        private String role;
        private String status;
        private String createdAt;
        private String lastLogin;
    }
}
