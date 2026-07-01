package com.therapy.earsforyou.repositories;

import java.util.List;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import com.therapy.earsforyou.model.entities.ChatMessage;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class RedisRepository {

    private final RedisTemplate<String, Object> redisTemplate;
    
    private static final String KEY_PREFIX = "chat_context:";

    public void saveToContext(Long userId, ChatMessage message){
        String key = KEY_PREFIX + userId;

        redisTemplate.opsForList().rightPush(key, message);

        redisTemplate.opsForList().trim(key, -10, -1);
    }

    public List<Object> getContext(Long userId) {
        return redisTemplate.opsForList().range(KEY_PREFIX + userId, 0, -1);
    }

    public void clearContext(Long userId) {
        redisTemplate.delete(KEY_PREFIX + userId);
    }

}
