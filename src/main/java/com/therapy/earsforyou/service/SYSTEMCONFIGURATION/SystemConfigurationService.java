package com.therapy.earsforyou.service.SYSTEMCONFIGURATION;

import com.therapy.earsforyou.model.entities.SystemAuditLogs;
import com.therapy.earsforyou.repositories.SystemAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SystemConfigurationService {
    private final StringRedisTemplate redisTemplate;
    private final SystemAuditLogRepository systemAuditLogRepository;

    private final static Logger log = LoggerFactory.getLogger(SystemConfigurationService.class);

    // We use a prefix so these settings don't get mixed up with Refresh Tokens or Rate Limits in Redis
    private static final String SETTINGS_PREFIX = "system:settings:";

    public void updateSetting(String key, String value, String actor) {
        redisTemplate.opsForValue().set(SETTINGS_PREFIX + key, value);
        log.info("⚙️ System Setting Updated -> {}: {}", key, value);

        // Log the action (we skip logging if it's the automated seeder to keep logs clean)
        if (!"SYSTEM".equals(actor)) {
            logAdminAction(actor, "UPDATED_SETTINGS", key + " changed to " + value);
        }
    }

    /**
     * Fetches a specific rule from Redis.
     */
    public String getSetting(String key, String defaultValue) {
        String value = redisTemplate.opsForValue().get(SETTINGS_PREFIX + key);
        return value != null ? value : defaultValue;
    }

    /**
     * Fetches all current settings.
     */
    public Map<String, String> getAllSettings() {
        Set<String> keys = redisTemplate.keys(SETTINGS_PREFIX + "*");
        Map<String, String> settings = new HashMap<>();

        if (keys != null) {
            for (String fullKey : keys) {
                String cleanKey = fullKey.replace(SETTINGS_PREFIX, "");
                String value = redisTemplate.opsForValue().get(fullKey);
                settings.put(cleanKey, value);
            }
        }

        return settings;
    }

    /**
     * Allows Admins to delete a setting entirely.
     */
    public void deleteSetting(String key, String adminEmail) {
        redisTemplate.delete(SETTINGS_PREFIX + key);
        log.info("🗑️ System Setting Deleted -> {}", key);
        logAdminAction(adminEmail, "DELETED_SETTINGS", "DELETED " + key + " setting from the system");
    }

    public void logAdminAction(String adminEmail, String action, String target) {
        SystemAuditLogs auditLog = SystemAuditLogs.builder()
                .adminEmail(adminEmail)
                .action(action)
                .target(target)
                .build();
        systemAuditLogRepository.save(auditLog);
    }
}
