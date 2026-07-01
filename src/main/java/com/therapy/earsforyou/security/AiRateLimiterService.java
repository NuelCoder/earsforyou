package com.therapy.earsforyou.security;

import com.therapy.earsforyou.exceptions.TooManyRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AiRateLimiterService {
    private final StringRedisTemplate redisTemplate;

    // Rule: Maximum 10 AI requests per minute per user
    private static final int MAX_REQUESTS_PER_MINUTE = 10;

    public void checkAndConsumeQuota(String userEmail) {
        String redisKey = "rate_limit:ai_chat:" + userEmail;

        // Increment the user's request count in Redis
        Long currentCount = redisTemplate.opsForValue().increment(redisKey);

        // If this is their first request in the window, set the 1-minute expiration timer
        if (currentCount != null && currentCount == 1) {
            redisTemplate.expire(redisKey, 1, TimeUnit.MINUTES);
        }

        // If they exceed the limit, block the request instantly
        if (currentCount != null && currentCount > MAX_REQUESTS_PER_MINUTE) {
            throw new TooManyRequestException("You are sending messages too fast. Please wait a moment before chatting again.");
        }
    }
}
