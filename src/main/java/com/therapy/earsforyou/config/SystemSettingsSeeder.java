package com.therapy.earsforyou.config;

import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SystemSettingsSeeder {

    private final SystemConfigurationService configService;

    private final static Logger log = LoggerFactory.getLogger(SystemSettingsSeeder.class);

    @Value("${brevo.apiKey:}")
    private String envBrevoApiKey;

    @EventListener(ApplicationReadyEvent.class)
    public void seedDefaultSettings() {

        if (envBrevoApiKey == null || envBrevoApiKey.trim().isEmpty()) {
            log.error("🛑 DEBUG: Spring Boot CANNOT see your Brevo API key! It is reading as empty.");
        } else {
            String maskedKey = envBrevoApiKey.length() > 5 ? envBrevoApiKey.substring(0, 5) + "..." : "TOO_SHORT";
            log.info("🟢 DEBUG: Spring Boot successfully found the Brevo key! It starts with: {}", maskedKey);
        }

        seedIfNotExists("api_base_url", "https://api.earsfor.you");
        seedIfNotExists("api_version", "v1");
        seedIfNotExists("api_rate_limit_per_minute", "120");
        seedIfNotExists("api_timeout_ms", "5000");

        seedIfNotExists("email_api_key", envBrevoApiKey);
        seedIfNotExists("email_sender_email", "badejoiseoluwa@gmail.com");
        seedIfNotExists("email_sender_name", "EarsForYou");

        seedIfNotExists("otp_length", "6");
        seedIfNotExists("otp_expiry_minutes", "10");
        seedIfNotExists("otp_max_attempts", "3");
        seedIfNotExists("otp_delivery_channel", "EMAIL");

        seedIfNotExists("jwt_expiry_minutes", "15");
        seedIfNotExists("jwt_refresh_expiry_days", "7");
        seedIfNotExists("security_max_login_attempts", "5");
        seedIfNotExists("session_timeout_minutes", "4320");
        seedIfNotExists("security_mfa_enabled", "true");
        seedIfNotExists("security_ip_whitelist_enabled", "false");

        seedIfNotExists("enable_ai_chat", "true");

        log.info("✅ Dynamic system configuration defaults verified in Redis.");
    }

    private void seedIfNotExists(String key, String defaultValue) {
        if (configService.getSetting(key, null) == null) {
            // Pass "SYSTEM" as the actor so it bypasses the SecurityContext requirement!
            configService.updateSetting(key, defaultValue, "SYSTEM");
        }
    }
}
