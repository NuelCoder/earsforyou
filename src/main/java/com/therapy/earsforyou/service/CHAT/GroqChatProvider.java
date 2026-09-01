package com.therapy.earsforyou.service.CHAT;

import com.therapy.earsforyou.enums.Generation;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@Primary
@RequiredArgsConstructor
public class GroqChatProvider implements ChatProvider {

    private final RestTemplate restTemplate;
    private final SystemConfigurationService configService;

    @Value("${groq.api.key}")
    private String groqApiKey;

    @Value("${groq.api.url:https://api.groq.com/openai/v1/chat/completions}")
    private String groqApiUrl;

    @Value("${groq.model:llama-3.1-70b-versatile}")
    private String groqModel;

    @Override
    public String generateTherapyResponse(String userMessage, List<Map<String, String>> conversationHistory, String userContext, Generation generation) {

        // 1. Check if AI is disabled by Admin
        if ("false".equals(configService.getSetting("enable_ai_chat", "true"))) {
            throw new BadRequestException("The AI Chat service is temporarily offline for maintenance.");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(groqApiKey);

        // 2. Retrieve demographic-specific prompt from Redis
        String basePrompt = resolveSystemPrompt(generation);

        // 3. Append Invisible Context (Mood/Journaling)
        String finalSystemPrompt = basePrompt;
        if (userContext != null && !userContext.isBlank()) {
            finalSystemPrompt += "\n\n" + userContext;
        }

        // 4. Construct Messages Payload
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", finalSystemPrompt));

        if (conversationHistory != null) {
            messages.addAll(conversationHistory);
        }
        messages.add(Map.of("role", "user", "content", userMessage));

        // 5. Build Request Body
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", groqModel);
        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.65);
        requestBody.put("max_completion_tokens", 150);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(groqApiUrl, entity, Map.class);
            Map<String, Object> responseBody = response.getBody();

            if (responseBody != null && responseBody.containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> messageObj = (Map<String, Object>) choices.get(0).get("message");
                    return (String) messageObj.get("content");
                }
            }
            throw new RuntimeException("Empty response received from Groq API");

        } catch (Exception e) {
            log.error("🚨 Groq API Error for generation [{}]: {}", generation, e.getMessage());
            throw new RuntimeException("The EarsForYou AI is currently resting. Please try again in a moment.", e);
        }
    }

    private String resolveSystemPrompt(Generation generation) {
        if (generation == null) {
            return configService.getSetting("ai_system_prompt_default", "You are a warm, empathetic friend.");
        }
        return switch (generation) {
            case GENERATION_X -> configService.getSetting("ai_system_prompt_genx", configService.getSetting("ai_system_prompt_default", ""));
            case MILLENNIAL -> configService.getSetting("ai_system_prompt_millennial", configService.getSetting("ai_system_prompt_default", ""));
            case GEN_Z -> configService.getSetting("ai_system_prompt_genz", configService.getSetting("ai_system_prompt_default", ""));
            default -> configService.getSetting("ai_system_prompt_default", "You are a warm, empathetic friend.");
        };
    }
}