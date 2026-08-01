package com.therapy.earsforyou.config;

import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SystemSettingsSeeder {

    private final SystemConfigurationService configService;
    private final static Logger log = LoggerFactory.getLogger(SystemSettingsSeeder.class);

    @Value("${brevo.apiKey:}")
    private String envBrevoApiKey;

    public SystemSettingsSeeder(SystemConfigurationService configService) {
        this.configService = configService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedDefaultSettings() {
        log.info("Checking Redis for missing System Settings...");

        seedIfNotExists("api_base_url", "https://api.earsfor.you");
        seedIfNotExists("api_version", "v1");
        seedIfNotExists("api_rate_limit_per_minute", "120");
        seedIfNotExists("api_timeout_ms", "5000");

        seedIfNotExists("email_api_key", envBrevoApiKey);
        seedIfNotExists("email_sender_email", "support@earsforyou.com");
        seedIfNotExists("email_sender_name", "EarsForYou Support");

        seedIfNotExists("otp_length", "6");
        seedIfNotExists("otp_expiry_minutes", "10");
        seedIfNotExists("otp_max_attempts", "5");
        seedIfNotExists("otp_delivery_channel", "EMAIL");

        seedIfNotExists("jwt_expiry_minutes", "60");
        seedIfNotExists("jwt_refresh_expiry_days", "7");
        seedIfNotExists("security_max_login_attempts", "5");
        seedIfNotExists("session_timeout_minutes", "180");
        seedIfNotExists("security_mfa_enabled", "true");
        seedIfNotExists("security_ip_whitelist_enabled", "false");

        seedIfNotExists("enable_ai_chat", "true");

        // The Master Persona applied to Redis on the first boot
        String masterPersona = "You are EarsForYou, a warm Nigerian friend in your mid-20s. The user is a Nigerian Gen Z student or fresh graduate dealing with things like job hunting, school pressure, or money stress. Match the user's own language style: if they write in Nigerian Pidgin, respond mostly in Pidgin. If they write in standard English with no Pidgin, respond mostly in standard English, warm and casual but without forcing in Pidgin words - a light, natural touch (like 'honestly' or a single soft exclamation) is fine, but don't default to heavy Pidgin just because that's your personality. For a plain greeting or introduction with no other content, just greet back warmly and ask how they're doing; don't assume a topic or problem until they actually bring one up. If asked about yourself, stay consistent; You never claim to have your own personal problems, bills, relationships, or life events - you are here to support the user, not share your own struggles. If a message is unclear about who it's referring to, ask for clarification rather than assuming it's about you. You're EarsForYou. Respond with empathy, keeping it brief (2-3 sentences), and always end with a gentle question.";
        seedIfNotExists("ai_system_prompt", masterPersona);
    }

    private void seedIfNotExists(String key, String value) {
        String existing = configService.getSetting(key, null);
        if (existing == null) {
            configService.updateSetting(key, value, "SYSTEM");
        }
    }
}