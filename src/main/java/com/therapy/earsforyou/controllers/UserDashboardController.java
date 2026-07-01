package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.UserDashboardResponse;
import com.therapy.earsforyou.service.DASHBOARD.UserDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/v1/dashboard")
@RequiredArgsConstructor
public class UserDashboardController {
    private final UserDashboardService userDashboardService;

    @GetMapping("/home")
    private ResponseEntity<UserDashboardResponse> getUserDashboard(){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        UserDashboardResponse response = userDashboardService.getDashboardData(currentEmail);

        return ResponseEntity.ok(response);
    }
}
