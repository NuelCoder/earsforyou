package com.therapy.earsforyou.service.EMAIL;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
@Service
public class BrevoEmailService {

    @Value("${EMAIL_APIKEY}")
    private String apiKey;

    @Value("${EMAIL_SENDER_EMAIL}")
    private String senderEmail;

    @Value("${EMAIL_NAME}")
    private String senderName;

    private final RestTemplate restTemplate = new RestTemplate();
    private final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    public void sendEmail(String toEmail, String subject, String content){
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", apiKey);

        Map<String, Object> body = Map.of(
                "sender", Map.of("name", senderName, "email", senderEmail),
                "to", List.of(Map.of("email", toEmail)),
                "subject", subject,
                "textContent", content
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            restTemplate.postForEntity(BREVO_URL, request, String.class);
            // Log updated to be generic
            System.out.println("✅ Brevo API: Email [" + subject + "] successfully sent to " + toEmail);
        } catch (Exception e) {
            System.err.println("❌ Brevo API Error: Failed to send email to " + toEmail);
            System.out.println("DEBUG - Sender Email is: [" + senderEmail + "]");
            System.err.println(e.getMessage());
        }
    }
}
