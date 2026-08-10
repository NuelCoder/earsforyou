package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.dtos.ChatHistoryDTO;
import com.therapy.earsforyou.model.dtos.ChatRequestDTO;
import com.therapy.earsforyou.model.entities.ChatMessage;
import com.therapy.earsforyou.service.CHAT.UserChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/users/chat")
@RequiredArgsConstructor
public class UserChatController {
    private final UserChatService userChatService;

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Map<String, String>> sendMessage(@Valid @RequestBody ChatRequestDTO request) {

        // This process might take 5-10 seconds depending on Hugging Face!
        String aiResponse = userChatService.processUserMessage(request.getMessage());

        return ResponseEntity.ok(Map.of("reply", aiResponse));
    }

    @GetMapping("/history")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<ChatHistoryDTO>> getHistory() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        List<ChatMessage> history = userChatService.getTop50ChatHistory(email);

        // 🚨 THE FIX: Map Role.USER to "user" and Role.ADMIN (AI) to "assistant" in lowercase!
        List<ChatHistoryDTO> dtos = history.stream()
                .map(msg -> ChatHistoryDTO.builder()
                        .content(msg.getContent())
                        .role(msg.getRole() == Role.USER ? "user" : "assistant")
                        .timestamp(msg.getTimestamp())
                        .build())
                .collect(Collectors.toList());

        return ResponseEntity.ok(dtos);
    }
    @GetMapping("/history/paginated")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Page<ChatMessage>> getHistoryPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(userChatService.getFullChatHistory(email, page, size));
    }
}
