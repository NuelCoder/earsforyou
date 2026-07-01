package com.therapy.earsforyou.service.LOGIN;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.AuthTokens;
import com.therapy.earsforyou.model.dtos.EmailEvent;
import com.therapy.earsforyou.model.dtos.LoginResponse;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.UserRepository;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.OTP.OtpService;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AccountRecoveryService {
    private final UserRepository userRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final UserDetailsService userDetailsService;
    private final OtpService otpService;
    private final Logger log = LoggerFactory.getLogger(AccountRecoveryService.class);

    public void initiateRecovery(String email) {
        User user = userRepository.findAnyByEmailIncludingDeleted(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (!user.isDeleted()) {
            throw new BadRequestException("This account is already active. Please log in normally.");
        }

        String otp = otpService.generateRecoveryOTP(user.getEmail());

        String body = "Welcome back to EarsForYou! Your account recovery OTP is: " + otp + ". It expires in 10 minutes.";

        EmailEvent emailEvent = new EmailEvent(
                email,
                "EarsForYou Account Recovery",
                body,
                "ACCOUNT RECOVERY"
        );

        kafkaTemplate.send("email-topic", emailEvent);
        log.info("Recovery OTP sent to Kafka for user: {}", email);
    }

    @Transactional
    public AuthTokens confirmRecovery(String email, String otp) {
        boolean isValid = otpService.validateRecoveryOTP(otp,email);
        if (!isValid) {
            throw new BadRequestException("Invalid or expired OTP");
        }

        User user = userRepository.findAnyByEmailIncludingDeleted(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        user.setDeleted(false);
        user.setActive(true);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        otpService.clearOtp(email);
        redisTemplate.delete("chat_context:" + email);

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        String accessToken = jwtUtil.generateToken(userDetails);
        String refreshToken = refreshTokenService.createRefreshToken(email);

        log.info("Account successfully recovered and logged in for user: {}", email);

        return new AuthTokens(accessToken, refreshToken);
    }
}
