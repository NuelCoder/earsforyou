package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.SystemSettingsDTO;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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

    @Value("${EMAIL_APIKEY:}")
    private String envBrevoApiKey;

    /**
     * RESET A SETTING TO DEFAULT (DELETE)
     * Allows an Admin to delete a custom rule, forcing the system to fall back
     * to its default value on the next request.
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

    @GetMapping
    public ResponseEntity<SystemSettingsDTO> getSettings() {
        // Fetch the raw flat map from Redis
        Map<String, String> raw = configService.getAllSettings();

        // Build the nested UI structure using safe parsing fallbacks
        SystemSettingsDTO response = SystemSettingsDTO.builder()
                .apiConfiguration(SystemSettingsDTO.ApiConfiguration.builder()
                        .baseUrl(raw.getOrDefault("api_base_url", "https://api.earsfor.you"))
                        .apiVersion(raw.getOrDefault("api_version", "v1"))
                        .rateLimitPerMinute(Integer.parseInt(raw.getOrDefault("api_rate_limit_per_minute", "120")))
                        .timeoutMs(Integer.parseInt(raw.getOrDefault("api_timeout_ms", "5000")))
                        .build())
                .emailConfiguration(SystemSettingsDTO.EmailConfiguration.builder()
                        .apiKey(maskApiKey(raw.getOrDefault("email_api_key", envBrevoApiKey))) // Masked for security on the frontend!
                        .senderEmail(raw.getOrDefault("email_sender_email", "badejoiseoluwa@gmail.com"))
                        .senderName(raw.getOrDefault("email_sender_name", "EarsForYou"))
                        .build())
                .otpConfiguration(SystemSettingsDTO.OtpConfiguration.builder()
                        .otpLength(Integer.parseInt(raw.getOrDefault("otp_length", "6")))
                        .otpExpiryMinutes(Integer.parseInt(raw.getOrDefault("otp_expiry_minutes", "10")))
                        .maxAttempts(Integer.parseInt(raw.getOrDefault("otp_max_attempts", "3")))
                        .deliveryChannel(raw.getOrDefault("otp_delivery_channel", "EMAIL"))
                        .build())
                .securitySettings(SystemSettingsDTO.SecuritySettings.builder()
                        .jwtExpiryMinutes(Integer.parseInt(raw.getOrDefault("jwt_expiry_minutes", "60")))
                        .refreshTokenExpiryDays(Integer.parseInt(raw.getOrDefault("jwt_refresh_expiry_days", "7")))
                        .maxLoginAttempts(Integer.parseInt(raw.getOrDefault("security_max_login_attempts", "5")))
                        .sessionTimeoutMinutes(Integer.parseInt(raw.getOrDefault("session_timeout_minutes", "30")))
                        .mfaEnabled(Boolean.parseBoolean(raw.getOrDefault("security_mfa_enabled", "true")))
                        .ipWhitelistEnabled(Boolean.parseBoolean(raw.getOrDefault("security_ip_whitelist_enabled", "false")))
                        .build())
                .aiConfiguration(SystemSettingsDTO.AiConfiguration.builder()
                        .enableAiChat(Boolean.parseBoolean(raw.getOrDefault("enable_ai_chat", "true")))

                        // 🚨 UPDATED: Mapping the 4 generation-specific prompts
                        .aiSystemPromptGenZ(raw.getOrDefault("ai_system_prompt_genz", "You are EarsForYou, a warm Nigerian friend in your mid-20s speaking to a Gen Z user. Keep it brief (2-3 sentences)."))
                        .aiSystemPromptMillennial(raw.getOrDefault("ai_system_prompt_millennial", "You are EarsForYou, a grounded, emotionally intelligent Nigerian peer in your 30s speaking to a Millennial. Keep it brief (2-3 sentences)."))
                        .aiSystemPromptGenX(raw.getOrDefault("ai_system_prompt_genx", "You are EarsForYou, a warm, calm, and deeply respectful confidant speaking to a Gen X adult. Keep it brief (2-3 sentences)."))
                        .aiSystemPromptDefault(raw.getOrDefault("ai_system_prompt_default", "You are EarsForYou, an empathetic therapist. Validate the user's feelings and keep answers concise, warm, and supportive."))
                        .build())
                .build();

        return ResponseEntity.ok(response);
    }

    @PatchMapping
    public ResponseEntity<Map<String, Object>> updateSettings(@RequestBody SystemSettingsDTO updates) {
        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        if (updates == null) {
            throw new BadRequestException("No settings provided for update.");
        }

        // Flatten the DTO back into Redis key-value pairs
        Map<String, String> flatUpdates = new HashMap<>();

        if (updates.getApiConfiguration() != null) {
            flatUpdates.put("api_base_url", updates.getApiConfiguration().getBaseUrl());
            flatUpdates.put("api_version", updates.getApiConfiguration().getApiVersion());
            flatUpdates.put("api_rate_limit_per_minute", String.valueOf(updates.getApiConfiguration().getRateLimitPerMinute()));
            flatUpdates.put("api_timeout_ms", String.valueOf(updates.getApiConfiguration().getTimeoutMs()));
        }

        if (updates.getEmailConfiguration() != null) {
            // Only update the API key if the admin actually typed a new one (ignoring the "*********" mask)
            if (updates.getEmailConfiguration().getApiKey() != null && !updates.getEmailConfiguration().getApiKey().contains("********")) {
                flatUpdates.put("email_api_key", updates.getEmailConfiguration().getApiKey());
            }
            flatUpdates.put("email_sender_email", updates.getEmailConfiguration().getSenderEmail());
            flatUpdates.put("email_sender_name", updates.getEmailConfiguration().getSenderName());
        }

        if (updates.getOtpConfiguration() != null) {
            flatUpdates.put("otp_length", String.valueOf(updates.getOtpConfiguration().getOtpLength()));
            flatUpdates.put("otp_expiry_minutes", String.valueOf(updates.getOtpConfiguration().getOtpExpiryMinutes()));
            flatUpdates.put("otp_max_attempts", String.valueOf(updates.getOtpConfiguration().getMaxAttempts()));
            flatUpdates.put("otp_delivery_channel", updates.getOtpConfiguration().getDeliveryChannel());
        }

        if (updates.getSecuritySettings() != null) {
            flatUpdates.put("jwt_expiry_minutes", String.valueOf(updates.getSecuritySettings().getJwtExpiryMinutes()));
            flatUpdates.put("jwt_refresh_expiry_days", String.valueOf(updates.getSecuritySettings().getRefreshTokenExpiryDays()));
            flatUpdates.put("security_max_login_attempts", String.valueOf(updates.getSecuritySettings().getMaxLoginAttempts()));
            flatUpdates.put("session_timeout_minutes", String.valueOf(updates.getSecuritySettings().getSessionTimeoutMinutes()));
            flatUpdates.put("security_mfa_enabled", String.valueOf(updates.getSecuritySettings().isMfaEnabled()));
            flatUpdates.put("security_ip_whitelist_enabled", String.valueOf(updates.getSecuritySettings().isIpWhitelistEnabled()));
        }

        if (updates.getAiConfiguration() != null) {
            flatUpdates.put("enable_ai_chat", String.valueOf(updates.getAiConfiguration().isEnableAiChat()));

            // 🚨 UPDATED: Pushing the 4 separate keys to Redis
            flatUpdates.put("ai_system_prompt_genz", updates.getAiConfiguration().getAiSystemPromptGenZ());
            flatUpdates.put("ai_system_prompt_millennial", updates.getAiConfiguration().getAiSystemPromptMillennial());
            flatUpdates.put("ai_system_prompt_genx", updates.getAiConfiguration().getAiSystemPromptGenX());
            flatUpdates.put("ai_system_prompt_default", updates.getAiConfiguration().getAiSystemPromptDefault());
        }


        // Clean out any null values just in case the frontend didn't send a full object
        flatUpdates.values().removeIf(java.util.Objects::isNull);

        // Instantly push to Redis and create Audit Logs
        flatUpdates.forEach((key, value) -> configService.updateSetting(key, value, adminEmail));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "System settings updated successfully. Changes are now live.");
        return ResponseEntity.ok(response);
    }

    private String maskApiKey(String key) {
        if (key == null || key.length() <= 8) return "";
        return key.substring(0, 4) + "****************" + key.substring(key.length() - 4);
    }
}