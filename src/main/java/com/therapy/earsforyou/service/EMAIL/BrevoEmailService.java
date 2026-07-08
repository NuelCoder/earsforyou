package com.therapy.earsforyou.service.EMAIL;

import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;
@Service
@RequiredArgsConstructor
public class BrevoEmailService {

    // Inject the dynamic configuration service instead of using @Value
    private final SystemConfigurationService configService;

    private final RestTemplate restTemplate = new RestTemplate();
    private final String BREVO_URL = "https://api.brevo.com/v3/smtp/email";

    public void sendEmail(String toEmail, String subject, String content){

        // 1. Fetch live settings directly from Redis (Admin Dashboard)
        String apiKey = configService.getSetting("email_api_key", "");
        String senderEmail = configService.getSetting("email_sender_email", "badejoiseoluwa@gmail.com");
        String senderName = configService.getSetting("email_sender_name", "EarsForYou Team");

        // 2. Safety Check: Prevent crashes if the Admin hasn't set the key yet
        if (apiKey == null || apiKey.trim().isEmpty() || apiKey.contains("********")) {
            System.err.println("❌ Brevo API Error: Email API Key is missing or invalid. Please update it in the Admin Settings Dashboard.");
            return;
        }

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
            System.out.println("✅ Brevo API: Email [" + subject + "] successfully sent to " + toEmail);
        } catch (Exception e) {
            System.err.println("❌ Brevo API Error: Failed to send email to " + toEmail);
            System.out.println("DEBUG - Sender Email is: [" + senderEmail + "]");
            System.err.println(e.getMessage());
        }
    }
}
