package com.therapy.earsforyou.service.CHAT;

import com.therapy.earsforyou.enums.RequestStatus;
import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.entities.AiTelemetryLogs;
import com.therapy.earsforyou.model.entities.ChatMessage;
import com.therapy.earsforyou.model.entities.JournalEntry;
import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.model.dtos.CrisisMessageDTO; // 🚨 ADDED
import com.therapy.earsforyou.repositories.AiTelemetryLogRepository;
import com.therapy.earsforyou.repositories.ChatMessageRepository;
import com.therapy.earsforyou.repositories.JournalEntryRepository;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import com.therapy.earsforyou.service.CHAT.ChatProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page; // 🚨 ADDED
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort; // 🚨 ADDED
import org.springframework.kafka.core.KafkaTemplate; // 🚨 ADDED
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserChatService {

    private final UserRepository userRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AiTelemetryLogRepository telemetryLogRepository;
    private final ChatProvider chatProvider;

    // 🚨 NEW: Injecting the Repositories
    private final MoodEntryRepository moodEntryRepository;
    private final JournalEntryRepository journalEntryRepository;

    // 🚨 BROUGHT BACK: The Kafka Template for the Crisis Safety Net
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public String processUserMessage(String rawMessage) {
        long startTime = System.currentTimeMillis();
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found"));

        // 🚨 BROUGHT BACK: Safety First: Fire-and-forget to Kafka for crisis analysis
        CrisisMessageDTO safetyCheck = new CrisisMessageDTO(userEmail, rawMessage);
        kafkaTemplate.send("chat-analysis-topic", safetyCheck);

        // 1. Save the User's message to the database
        ChatMessage userMsg = ChatMessage.builder()
                .user(user)
                .role(Role.USER)
                .content(rawMessage)
                .build();
        chatMessageRepository.save(userMsg);

        // 2. Fetch the last 10 messages for context (Oldest first for the AI)
        List<ChatMessage> history = chatMessageRepository.findTop10ByUserOrderByTimestampDesc(user);

        Collections.reverse(history); // AI needs to read top-to-bottom

        // Map them into the JSON format Hugging Face expects
        List<Map<String, String>> mappedHistory = history.stream()
                .filter(msg -> !msg.getChatId().equals(userMsg.getChatId())) // Exclude the one we just saved
                .map(msg -> Map.of(
                        "role", msg.getRole() == Role.USER ? "user" : "assistant",
                        "content", msg.getContent()
                ))
                .collect(Collectors.toList());

        // 🚨 NEW: Build the secret context block!
        String dynamicContext = buildSilentContext(user);

        try {
            // 3. Call Hugging Face!
            String aiResponse = chatProvider.generateTherapyResponse(rawMessage, mappedHistory, dynamicContext);

            // 4. Save the AI's response to the database
            ChatMessage aiMsg = ChatMessage.builder()
                    .user(user)
                    .role(Role.ADMIN) // Assuming Role.ADMIN or Role.SYSTEM acts as the AI role in your DB
                    .content(aiResponse)
                    .build();
            chatMessageRepository.save(aiMsg);

            // 5. Log SUCCESS for the Admin Telemetry Dashboard
            logTelemetry(startTime, RequestStatus.SUCCESS, null);

            return aiResponse;

        } catch (Exception e) {
            // 6. Log FAILURE for the Admin Telemetry Dashboard
            logTelemetry(startTime, RequestStatus.FAILED, e.getMessage());
            throw new BadRequestException(e.getMessage());
        }
    }

    private void logTelemetry(long startTime, RequestStatus status, String errorMsg) {
        long duration = System.currentTimeMillis() - startTime;

        AiTelemetryLogs log = AiTelemetryLogs.builder()
                .modelName("HuggingFace-Llama3.2") // Added the required modelName!
                .status(status)
                .latencyMs(duration)               // Changed from responseTimeMs
                .errorMessage(errorMsg)
                .build();


        telemetryLogRepository.save(log);
    }

    // 🚨 NEW: The Context Engine
    private String buildSilentContext(User user) {
        StringBuilder context = new StringBuilder();

        // We only care about data from the last 24 hours to keep the AI focused on the present!
        LocalDateTime yesterday = LocalDateTime.now().minusHours(24);

        MoodEntry recentMood = moodEntryRepository.findFirstByUserOrderByCreatedAtDesc(user);
        JournalEntry recentJournal = journalEntryRepository.findFirstByUserOrderByCreatedAtDesc(user);

        boolean hasMood = recentMood != null && recentMood.getCreatedAt().isAfter(yesterday);
        boolean hasJournal = recentJournal != null && recentJournal.getCreatedAt().isAfter(yesterday);

        if (hasMood || hasJournal) {
            context.append("--- INVISIBLE USER CONTEXT ---\n");
            context.append("The user has logged the following data in the last 24 hours. Use this to softly guide your empathy, but DO NOT explicitly say 'I read your journal' or 'I saw your mood log' unless they mention it first.\n");

            if (hasMood) {
                context.append("- Recent Mood: ").append(recentMood.getPrimaryMood())
                        .append(" (Stress: ").append(recentMood.getStressLevel()).append("/10, ")
                        .append("Energy: ").append(recentMood.getEnergyLevel()).append("/10)\n");
            }
            if (hasJournal) {
                // Truncate journal if it's too long to save AI processing tokens (first 400 chars)
                // Note: Change 'getContent()' below to whatever you named the text field in your JournalEntry class!
                String journalText = recentJournal.getContent();
                if (journalText != null && journalText.length() > 400) {
                    journalText = journalText.substring(0, 400) + "...";
                }
                context.append("- Recent Journal Entry: \"").append(journalText).append("\"\n");
            }
        }

        return context.toString();
    }

    // 🚨 BROUGHT BACK: Migrated the history fetching methods from the old ChatService!
    public Page<ChatMessage> getFullChatHistory(String email, int page, int size){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        // Note: Make sure "createdAt" matches your ChatMessage entity's timestamp field!
        return chatMessageRepository.findByUser(user, PageRequest.of(page, size, Sort.by("createdAt").ascending()));
    }

    public List<ChatMessage> getTop50ChatHistory(String email){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        List<ChatMessage> messages = chatMessageRepository.findTop50ByUserOrderByTimestampDesc(user);
        Collections.reverse(messages);

        // Note: Make sure your repository has this method using "CreatedAt" or "Timestamp"
        return messages;
    }
}