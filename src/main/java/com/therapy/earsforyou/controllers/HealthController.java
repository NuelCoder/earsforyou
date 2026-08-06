package com.therapy.earsforyou.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    // Maps to the absolute root of your domain (e.g., https://earsforyou-api.onrender.com/)
    @GetMapping("/")
    public ResponseEntity<Map<String, String>> welcome() {
        return ResponseEntity.ok(Map.of(
                "status", "online",
                "message", "EarsForYou API is live and running!",
                "version", "v1"
        ));
    }
}
