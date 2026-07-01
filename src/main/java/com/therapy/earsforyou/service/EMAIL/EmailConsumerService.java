package com.therapy.earsforyou.service.EMAIL;

import com.therapy.earsforyou.model.dtos.EmailEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailConsumerService {

    private final BrevoEmailService brevoEmailService;

    @KafkaListener(topics = "email-topic", groupId = "therapy-group")
    public void listen(EmailEvent event) {
        log.info("Received Email request for: {}", event.getTo());

        try {
            brevoEmailService.sendEmail(
                    event.getTo(),
                    event.getSubject(),
                    event.getBody()
            );

        } catch (Exception e) {
            log.error("Failed to hand off email event to Brevo for {}: {}", event.getTo(), e.getMessage());
        }
    }
}