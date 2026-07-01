package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.MoodEntryRequest;
import com.therapy.earsforyou.model.dtos.MoodEntryResponse;
import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.service.MOOD.MoodTrackingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/v1/mood")
@RequiredArgsConstructor
public class MoodTrackingController {
    private final MoodTrackingService moodTrackingService;

    // Endpoint to save a new mood/journal check-in
    @PostMapping("/log")
    public ResponseEntity<MoodEntryResponse>logMood(@Valid @RequestBody MoodEntryRequest request){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        MoodEntry savedEntry = moodTrackingService.logMood(currentEmail,request);

        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(savedEntry));
    }

    // Endpoint to populate the frontend Emotional Analytics Dashboard
    @GetMapping("/analytics")
    public ResponseEntity<List<MoodEntryResponse>> getWeeklyAnalytics() {

        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        List<MoodEntry> analytics = moodTrackingService.getWeeklyAnalytics(currentEmail);

        List<MoodEntryResponse> responseList = analytics.stream()
                .map(this::mapToResponse)
                .toList();

        return ResponseEntity.ok(responseList);
    }

   // Endpoint to fetch the current check-in streak for the Home Dashboard
    @GetMapping("/streak")
    public ResponseEntity<Map<String, Integer>> getCurrentStreak() {

        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        int streak = moodTrackingService.calculateCurrentStreak(currentEmail);

        return ResponseEntity.ok(Map.of("streak", streak));
    }

    private MoodEntryResponse mapToResponse(MoodEntry entry) {
        return MoodEntryResponse.builder()
                .id(entry.getId())
                .primaryMood(entry.getPrimaryMood())
                .moodIntensity(entry.getMoodIntensity())
                .stressLevel(entry.getStressLevel())
                .energyLevel(entry.getEnergyLevel())
                .createdAt(entry.getCreatedAt())
                .build();
    }
}
