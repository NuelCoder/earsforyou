package com.therapy.earsforyou.config;

import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SystemSettingsSeeder {

    private final SystemConfigurationService configService;

    private final static Logger log = LoggerFactory.getLogger(SystemSettingsSeeder.class);

    // This runs automatically the exact moment Spring Boot finishes starting
    @EventListener(ApplicationReadyEvent.class)
    public void seedDefaultSettings() {
        seedIfNotExists("api_rate_limit_per_minute", "60");
        seedIfNotExists("jwt_expiry_minutes", "1440"); // 24 hours
        seedIfNotExists("session_timeout_minutes", "30");
        seedIfNotExists("global_timeout_ms", "5000");

        log.info("✅ Dynamic system configuration defaults verified in Redis.");
    }

    private void seedIfNotExists(String key, String defaultValue) {
        if (configService.getSetting(key, null) == null) {
            // Pass "SYSTEM" as the actor so it bypasses the SecurityContext requirement!
            configService.updateSetting(key, defaultValue, "SYSTEM");
        }
    }
}
