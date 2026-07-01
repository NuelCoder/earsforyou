package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("api/v1/admins/settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSettingController {

    private final SystemConfigurationService configService;

    /**
     * 1. GET ALL SETTINGS
     * Called by the frontend when the Admin opens the "Settings" page.
     * Returns a JSON object of all current system rules.
     */
    @GetMapping
    public ResponseEntity<Map<String, String>> getAllSettings() {
        Map<String, String> currentSettings = configService.getAllSettings();
        return ResponseEntity.ok(currentSettings);
    }

    /**
     * 2. UPDATE SETTINGS (PATCH)
     * Called when the Admin clicks "Save Changes".
     * PATCH is used because they might only be updating 1 or 2 settings out of 10.
     */
    @PatchMapping
    public ResponseEntity<Map<String, Object>> updateSettings(@RequestBody Map<String, String> updates) {

        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        if (updates == null || updates.isEmpty()) {
            throw new BadRequestException("No settings provided for update.");
        }

        // Loop through the JSON payload and update Redis instantly, passing the adminEmail!
        updates.forEach((key, value) -> configService.updateSetting(key, value, adminEmail));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "System settings updated successfully. Changes are now live.");
        response.put("updatedKeys", updates.keySet());

        return ResponseEntity.ok(response);
    }

    /**
     * 3. RESET A SETTING TO DEFAULT (DELETE)
     * Optional but highly recommended. Allows an Admin to delete a custom rule,
     * forcing the system to fall back to its default value on the next request.
     */
    @DeleteMapping("/{key}")
    public ResponseEntity<Map<String, Object>> resetSettingToDefault(@PathVariable String key) {

        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        // Pass the email down to the service
        configService.deleteSetting(key, adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Setting '" + key + "' has been reset to system default.");
        return ResponseEntity.ok(response);
    }
}
