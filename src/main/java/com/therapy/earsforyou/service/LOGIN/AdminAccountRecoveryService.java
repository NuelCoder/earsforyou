package com.therapy.earsforyou.service.LOGIN;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.AuthTokens;
import com.therapy.earsforyou.model.dtos.EmailEvent;
import com.therapy.earsforyou.model.dtos.LoginResponse;

import com.therapy.earsforyou.model.entities.Admin;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.AdminRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.OTP.OtpService;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Service
public class AdminAccountRecoveryService {
    private final AdminRepository adminRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final UserDetailsService userDetailsService;
    private final SystemConfigurationService configService;
    private final OtpService otpService;
    private final Logger log = LoggerFactory.getLogger(AdminAccountRecoveryService.class);

    public void initiateRecovery(String adminEmail) {
        Admin admin = adminRepository.findAnyByAdminEmailIncludingDeleted(adminEmail)
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (!admin.isDeleted()) {
            throw new BadRequestException("This account is already active. Please log in normally.");
        }

        String otp = otpService.generateAdminRecoveryOTP(admin.getAdminEmail());

        String otpExpiryMinutes = configService.getSetting("otp_expiry_minutes", "10");

        String body = "Welcome back to EarsForYou! Your account recovery OTP is: " + otp +
                ". It expires in " + otpExpiryMinutes + " minutes.";

        EmailEvent emailEvent = new EmailEvent(
                adminEmail,
                "EarsForYou Account Recovery",
                body,
                "ACCOUNT RECOVERY"
        );

        kafkaTemplate.send("email-topic", emailEvent);
        log.info("Recovery OTP sent to Kafka for user: {}", adminEmail);
    }

    @Transactional
    public AuthTokens confirmRecovery(String adminEmail, String otp) {
        boolean isValid = otpService.validateAdminRecoveryOTP(otp,adminEmail);
        if (!isValid) {
            throw new BadRequestException("Invalid or expired OTP");
        }

        Admin admin = adminRepository.findAnyByAdminEmailIncludingDeleted(adminEmail)
                .orElseThrow(() -> new BadRequestException("User not found"));

        admin.setDeleted(false);
        admin.setActive(true);
        admin.setUpdatedAt(LocalDateTime.now());
        adminRepository.save(admin);

        otpService.clearOtp(adminEmail);
        redisTemplate.delete("chat_context:" + adminEmail);

        UserDetails userDetails = userDetailsService.loadUserByUsername(adminEmail);
        String accessToken = jwtUtil.generateToken(userDetails);
        String refreshToken = refreshTokenService.createRefreshToken(adminEmail);

        log.info("Account successfully recovered and logged in for user: {}", adminEmail);

        return new AuthTokens(accessToken, refreshToken);
    }
}
