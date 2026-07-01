package com.therapy.earsforyou.service.ANALYSIS;

import com.therapy.earsforyou.model.dtos.CrisisMessageDTO;
import com.therapy.earsforyou.model.dtos.EmailEvent;
import com.therapy.earsforyou.model.entities.EmergencyResource;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.EmergencyResourceRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class CrisisConsumer {
    private final CrisisService crisisService;
    private final UserRepository userRepository;
    private final EmergencyResourceRepository emergencyResourceRepository;

    private static final List<String> DANGER_WORDS = List.of(
            "suicide", "hurt myself", "kill myself", "end it all", "self-harm", "want to die"
    );
    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;

    @KafkaListener(topics = "chat-analysis-topic", groupId = "safety-group")
    public void analyzeMessage(CrisisMessageDTO messageDTO) {
        String content = messageDTO.getContent().toLowerCase();

        boolean isCrisis = DANGER_WORDS.stream()
                .anyMatch(content::contains);

        if (isCrisis) {
            triggerCrisisAlert(messageDTO);
        }
    }

    private void triggerCrisisAlert(CrisisMessageDTO messageDTO) {
        log.error("!!! CRISIS DETECTED !!!");
        log.error("Student Email: {}", messageDTO.getEmail());

        // 1. Save alert to the crisis table for Admin audit
        crisisService.recordCrisis(messageDTO.getEmail(), messageDTO.getContent());

        try {

            Optional<User> userOptional = userRepository.findByEmail(messageDTO.getEmail());
            String country = userOptional.isPresent() ? userOptional.get().getCountry() : "Global";

            List<EmergencyResource> localResources = emergencyResourceRepository.findByCountryOrCountry(country, "Global");

            // Build the dynamic resource list for the email
            StringBuilder resourceText = new StringBuilder();
            if (localResources != null && !localResources.isEmpty()) {
                for (EmergencyResource res : localResources) {
                    resourceText.append("📞 ").append(res.getName())
                            .append(": ").append(res.getContactInfo()).append("\n");
                }
            } else {
                // Safe fallback just in case the Admin hasn't added anything to the DB yet
                resourceText.append("🌐 International Helpline: findahelpline.com\n");
            }

            EmailEvent emailEvent = new EmailEvent();
            emailEvent.setTo(messageDTO.getEmail());
            emailEvent.setSubject("EarsForYou: We are here to support you");

            String emailBody = "Hi there,\n\n" +
                    "During our recent conversation, we noticed you might be going through an incredibly difficult time. " +
                    "EarsForYou is here to listen, but your safety is the most important thing in the world.\n\n" +
                    "If you are feeling overwhelmed, please know there are real people who care and want to help right now. " +
                    "Consider reaching out to these free, confidential professional resources:\n\n" +
                    resourceText.toString() + "\n" +
                    "Please take care of yourself. You are not alone.\n\n" +
                    "Warmly,\n" +
                    "The EarsForYou Team";

            emailEvent.setBody(emailBody);
            kafkaTemplate.send("email-topic", emailEvent);

            log.info("✅ Crisis email successfully dispatched with localized resources for {}", messageDTO.getEmail());

        } catch (Exception e) {
            log.error("❌ Failed to dispatch crisis email: {}", e.getMessage());
        }
    }
}