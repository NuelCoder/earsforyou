package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.EmergencyDashboardResponse;
import com.therapy.earsforyou.service.USER.UserSupportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/support")
@RequiredArgsConstructor
public class UserSupportController {

    private final UserSupportService userSupportService;

    /**
     * Powers the "Get Immediate Help" section on the Support Tab
     */
    @GetMapping("/emergency-resources")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<EmergencyDashboardResponse.ResourceDTO>> getLocalResources() {
        return ResponseEntity.ok(userSupportService.getLocalEmergencyResources());
    }
}