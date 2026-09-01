package com.therapy.earsforyou.model.dtos;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SystemSettingsDTO {
    private ApiConfiguration apiConfiguration;
    private EmailConfiguration emailConfiguration;
    private OtpConfiguration otpConfiguration;
    private SecuritySettings securitySettings;
    private AiConfiguration aiConfiguration;

    @Data
    @Builder
    public static class AiConfiguration {
        private boolean enableAiChat;
        private String aiSystemPromptGenZ;
        private String aiSystemPromptMillennial;
        private String aiSystemPromptGenX;
        private String aiSystemPromptDefault;
    }

    @Data
    @Builder
    public static class ApiConfiguration {
        private String baseUrl;
        private String apiVersion;
        private int rateLimitPerMinute;
        private int timeoutMs;
    }

    @Data
    @Builder
    public static class EmailConfiguration {
        private String apiKey;
        private String senderEmail;
        private String senderName;
    }

    @Data
    @Builder
    public static class OtpConfiguration {
        private int otpLength;
        private int otpExpiryMinutes;
        private int maxAttempts;
        private String deliveryChannel; // EMAIL, SMS, BOTH
    }

    @Data
    @Builder
    public static class SecuritySettings {
        private int jwtExpiryMinutes;
        private int refreshTokenExpiryDays;
        private int maxLoginAttempts;
        private int sessionTimeoutMinutes;
        private boolean mfaEnabled;
        private boolean ipWhitelistEnabled;
    }
}
