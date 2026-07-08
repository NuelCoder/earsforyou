package com.therapy.earsforyou.service.LOGOUT;

import com.therapy.earsforyou.service.LOGIN.SessionTrackerService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class LogoutService {
    private final StringRedisTemplate redisTemplate;
    private final SessionTrackerService sessionTrackerService;

    private static final String BLACKLIST_PREFIX = "jwt_blacklist:";

    public void logout(String token, long tokenExpiryEpochSeconds){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (Objects.isNull(authentication) || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User not authenticated");
        }
        long now = Instant.now().getEpochSecond();
        long remainingTimeSeconds = tokenExpiryEpochSeconds - now;

        if (remainingTimeSeconds > 0){
            redisTemplate.opsForValue().set(
                    BLACKLIST_PREFIX + token,
                    "blacklisted",
                    Duration.ofSeconds(remainingTimeSeconds)
            );
        }

        String email = authentication.getName();
        sessionTrackerService.killSession(email);
    }

    public boolean isTokenBlacklisted(String token) {
       return redisTemplate.hasKey(BLACKLIST_PREFIX + token);
    }
}
