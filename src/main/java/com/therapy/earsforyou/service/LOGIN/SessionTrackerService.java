package com.therapy.earsforyou.service.LOGIN;

import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class SessionTrackerService {

    private final StringRedisTemplate redisTemplate;
    private final SystemConfigurationService configService;

    private static final String SESSION_KEY_PREFIX = "active_session:";

    /**
     * Starts or resets the idle timeout countdown for the user.
     */
    public void refreshSession(String email) {
        long timeoutMinutes = Long.parseLong(configService.getSetting("session_timeout_minutes", "4320"));
        redisTemplate.opsForValue().set(SESSION_KEY_PREFIX + email, "ACTIVE", Duration.ofMinutes(timeoutMinutes));
    }

    /**
     * Checks if the user's session has expired due to inactivity.
     */
    public boolean isSessionAlive(String email) {
        return redisTemplate.hasKey(SESSION_KEY_PREFIX + email);
    }

    /**
     * Kills the session immediately (used during Logout).
     */
    public void killSession(String email) {
        redisTemplate.delete(SESSION_KEY_PREFIX + email);
    }
}