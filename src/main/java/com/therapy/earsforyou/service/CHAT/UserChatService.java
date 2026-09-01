package com.therapy.earsforyou.service.CHAT;

import com.therapy.earsforyou.enums.RequestStatus;
import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.entities.AiTelemetryLogs;
import com.therapy.earsforyou.model.entities.ChatMessage;
import com.therapy.earsforyou.model.entities.JournalEntry;
import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.model.dtos.CrisisMessageDTO;
import com.therapy.earsforyou.repositories.AiTelemetryLogRepository;
import com.therapy.earsforyou.repositories.ChatMessageRepository;
import com.therapy.earsforyou.repositories.JournalEntryRepository;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.kafka.core.KafkaTemplate;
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

    private final MoodEntryRepository moodEntryRepository;
    private final JournalEntryRepository journalEntryRepository;

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public String processUserMessage(String rawMessage) {
        long startTime = System.currentTimeMillis();
        String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found"));

        CrisisMessageDTO safetyCheck = new CrisisMessageDTO(userEmail, rawMessage);
        kafkaTemplate.send("chat-analysis-topic", safetyCheck);

        ChatMessage userMsg = ChatMessage.builder()
                .user(user)
                .role(Role.USER)
                .content(rawMessage)
                .build();
        chatMessageRepository.save(userMsg);

        List<ChatMessage> history = chatMessageRepository.findTop10ByUserOrderByTimestampDesc(user);
        Collections.reverse(history);

        List<Map<String, String>> mappedHistory = history.stream()
                .filter(msg -> !msg.getChatId().equals(userMsg.getChatId()))
                .map(msg -> Map.of(
                        "role", msg.getRole() == Role.USER ? "user" : "assistant",
                        "content", msg.getContent()
                ))
                .collect(Collectors.toList());

        String dynamicContext = buildSilentContext(user);

        try {
            // 🚨 PASSING THE USER'S GENERATION TO GROQ
            String aiResponse = chatProvider.generateTherapyResponse(rawMessage, mappedHistory, dynamicContext, user.getGeneration());

            ChatMessage aiMsg = ChatMessage.builder()
                    .user(user)
                    .role(Role.ADMIN)
                    .content(aiResponse)
                    .build();
            chatMessageRepository.save(aiMsg);

            logTelemetry(startTime, RequestStatus.SUCCESS, null);

            return aiResponse;

        } catch (Exception e) {
            logTelemetry(startTime, RequestStatus.FAILED, e.getMessage());
            throw new BadRequestException(e.getMessage());
        }
    }

    private void logTelemetry(long startTime, RequestStatus status, String errorMsg) {
        long duration = System.currentTimeMillis() - startTime;

        AiTelemetryLogs log = AiTelemetryLogs.builder()
                .modelName("Groq-Llama-3.1")
                .status(status)
                .latencyMs(duration)
                .errorMessage(errorMsg)
                .build();

        telemetryLogRepository.save(log);
    }

    private String buildSilentContext(User user) {
        StringBuilder context = new StringBuilder();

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
                String journalText = recentJournal.getContent();
                if (journalText != null && journalText.length() > 400) {
                    journalText = journalText.substring(0, 400) + "...";
                }
                context.append("- Recent Journal Entry: \"").append(journalText).append("\"\n");
            }
        }

        return context.toString();
    }

    public Page<ChatMessage> getFullChatHistory(String email, int page, int size){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        return chatMessageRepository.findByUser(user, PageRequest.of(page, size, Sort.by("createdAt").ascending()));
    }

    public List<ChatMessage> getTop50ChatHistory(String email){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        List<ChatMessage> messages = chatMessageRepository.findTop50ByUserOrderByTimestampDesc(user);
        Collections.reverse(messages);

        return messages;
    }
}