package com.therapy.earsforyou.service.CHAT;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Primary
public class HuggingFaceChatService implements ChatProvider {

    private final SystemConfigurationService configService;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${huggingface.endpoint.url:}")
    private String huggingFaceUrl;

    @Value("${huggingface.api.key:}")
    private String huggingFaceToken;

    public HuggingFaceChatService(SystemConfigurationService configService) {
        this.configService = configService;
        this.objectMapper = new ObjectMapper();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(10000);
        requestFactory.setReadTimeout(120000);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public String generateTherapyResponse(String userMessage, List<Map<String, String>> conversationHistory, String userContext) {

        if ("false".equals(configService.getSetting("enable_ai_chat", "true"))) {
            throw new BadRequestException("The AI Chat service is temporarily offline for maintenance.");
        }

        String systemPrompt = configService.getSetting("ai_system_prompt", "You are EarsForYou, a warm Nigerian friend in your mid-20s.");

        if (userContext != null && !userContext.isBlank()) {
            systemPrompt += "\n\nUser Current Context: " + userContext;
        }

        // Use a list of Maps where the Map value is Object to allow for flexible JSON construction
        List<Map<String, Object>> messagesPayload = new ArrayList<>();
        messagesPayload.add(Map.of("role", "system", "content", systemPrompt));

        // Sanitize and Alternate History
        String lastRole = "system";
        if (conversationHistory != null) {
            for (Map<String, String> msg : conversationHistory) {
                String role = msg.get("role") != null ? msg.get("role").toLowerCase() : "user";
                String content = msg.get("content") != null ? msg.get("content") : "";

                if (role.equals(lastRole)) {
                    // Merge consecutive roles to prevent Llama validation errors
                    Map<String, Object> lastMsg = messagesPayload.get(messagesPayload.size() - 1);
                    String newContent = lastMsg.get("content") + "\n" + content;
                    messagesPayload.set(messagesPayload.size() - 1, Map.of("role", role, "content", newContent));
                } else {
                    messagesPayload.add(Map.of("role", role, "content", content));
                    lastRole = role;
                }
            }
        }

        // Add user message
        if ("user".equals(lastRole)) {
            // Append to last user message if consecutive
            Map<String, Object> lastMsg = messagesPayload.get(messagesPayload.size() - 1);
            String newContent = lastMsg.get("content") + "\n" + userMessage;
            messagesPayload.set(messagesPayload.size() - 1, Map.of("role", "user", "content", newContent));
        } else {
            messagesPayload.add(Map.of("role", "user", "content", userMessage));
        }

        // FINAL PAYLOAD
        Map<String, Object> requestBody = Map.of(
                "model", "Earsforyou_Genz_Model",
                "temperature", 0.7,
                "max_tokens", 400,
                "messages", messagesPayload
        );

        System.out.println("🚨 SENDING JSON PAYLOAD: " + requestBody);

        try {
            // 🚨 FIX: Extract as raw byte[] to bypass strict Spring Content-Type crashes
            byte[] rawResponse = restClient.post()
                    .uri(huggingFaceUrl.trim())
                    .header("Authorization", "Bearer " + huggingFaceToken.trim())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON) // explicitly request JSON
                    .body(requestBody)
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), (req, res) -> {
                        String err = new String(res.getBody().readAllBytes());
                        System.err.println("🚨 REAL PYTHON ERROR: " + err);
                        throw new RuntimeException("API Error: " + err);
                    })
                    .body(byte[].class); // Read raw bytes no matter what!

            // 1. Convert bytes to string so we can actually see it
            String rawString = new String(rawResponse);

            // 2. If HF is doing something weird, this will print the hidden message!
            if (!rawString.trim().startsWith("{")) {
                System.err.println("🚨 HF RETURNED NON-JSON STREAM: " + rawString);
                throw new RuntimeException("Hugging Face returned an invalid format.");
            }

            // 3. Manually parse the JSON now that we know it's safe
            Map response = objectMapper.readValue(rawString, Map.class);
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");

            return (String) message.get("content");

        } catch (Exception e) {
            System.err.println("🚨 HF API General Error: " + e.getMessage());
            e.printStackTrace(); // Print full stack trace for debugging
            throw new RuntimeException("The EarsForYou AI is currently resting. Please try again in a moment.", e);
        }
    }
}