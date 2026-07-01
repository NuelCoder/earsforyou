package com.therapy.earsforyou.service.CHAT;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.CrisisMessageDTO;
import com.therapy.earsforyou.model.entities.ChatMessage;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.ChatMessageRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final OllamaChatModel chatModel;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String CONTEXT_PREFIX = "chat_context:";

    @Transactional
    public String generateTherapyResponse(String email, String userMessage){

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        String redisKey = CONTEXT_PREFIX + email;

        // Safety First: Fire-and-forget to Kafka for crisis analysis
        // This runs in the background so the user doesn't wait.
        CrisisMessageDTO safetyCheck = new CrisisMessageDTO(email, userMessage);
        kafkaTemplate.send("chat-analyse-topic", safetyCheck);

        // Retrieve "Short-Term Memory" from Redis
        List<String> context = getChatContext(redisKey);
        if (context == null) context = new ArrayList<>();

        // Construct the Prompt (System Instruction + Sliding Window History)
        String systemPrompt = String.format(
                "You are EarsForYou, a compassionate AI therapist. You are talking to %s. " +
                        "Be empathetic, calm, and concise. Never judge. Provide a safe space.",
                user.getName()
        );

        StringBuilder fullPrompt = new StringBuilder(systemPrompt + "\n\nContext:\n");
        for (String msg : context) {
            fullPrompt.append(msg).append("\n");
        }
        fullPrompt.append("User: ").append(userMessage).append("\nAssistant:");

        // Call Ollama (Llama 3)
        String aiResponse = chatModel.call(fullPrompt.toString());

        // Update Redis (Sliding Window: Keep only the last 10 messages)
        context.add("User: " + userMessage);
        context.add("Assistant: " + aiResponse);
        if (context.size() > 10) {
            context = context.subList(context.size() - 10, context.size());
        }
        redisTemplate.opsForValue().set(redisKey, context, Duration.ofHours(4));

        // Save user input
        saveMessage(user,userMessage, Role.USER);
        // Save AI response
        saveMessage(user,aiResponse, Role.ASSISTANT);

        return aiResponse;
    }
    public Page<ChatMessage> getFullChatHistory(String email,int page, int size){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));
        return chatMessageRepository.findByUser(user, PageRequest.of(page,size, Sort.by("timestamp").ascending()));
    }

    public List<ChatMessage> getTop50ChatHistory(String email){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));
        return chatMessageRepository.findTop50ByUserOrderByTimestampDesc(user);
    }
    private void saveMessage(User user, String content, Role role) {
        ChatMessage chatMessage = ChatMessage.builder()
                .user(user)
                .content(content)
                .role(role)
                .build();
        chatMessageRepository.save(chatMessage);
    }

    private List<String> getChatContext(String redisKey) {
        Object rawData = redisTemplate.opsForValue().get(redisKey);

        if (rawData instanceof List<?>) {
            // Safe way to cast to List<String>
            return ((List<?>) rawData).stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .collect(java.util.stream.Collectors.toList());
        }

        return new java.util.ArrayList<>();
    }
}
