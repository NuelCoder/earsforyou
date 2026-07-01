package com.therapy.earsforyou.service.OTP;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.repositories.AdminRepository;
import com.therapy.earsforyou.repositories.PendingAdminRepository;
import com.therapy.earsforyou.repositories.PendingUserRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class OtpService {
    private final StringRedisTemplate redisTemplate;

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final PendingUserRepository pendingUserRepository;
    private final PendingAdminRepository pendingAdminRepository;


    private static final String OTP_KEY = "otp:";
    private static final String ATTEMPT_KEY = "otp_attempts:";
    private static final String COOLDOWN_KEY = "otp_cooldown:";


    private final int OTP_EXPIRY_MINUTES = 10;
    private final int OTP_COOLDOWN_SECONDS = 60;
    private final int MAX_ATTEMPTS = 5;

    public String generateRegistrationOTP(String email){
        if (pendingUserRepository.findByEmail(email).isEmpty()){
            throw new BadRequestException("No pending user found for this email: " + email);
        }
        return createAndStoreOtp(email);
    }

    public String generateAdminRegistrationOTP(String adminEmail){
        if (pendingAdminRepository.findByAdminEmail(adminEmail).isEmpty()){
            throw new BadRequestException("No pending admin found for this email: " + adminEmail);
        }
        return createAndStoreOtp(adminEmail);
    }

    public String generateForgottenPasswordOTP(String email){
        if (userRepository.findByEmail(email).isEmpty()){
            throw new BadRequestException("No user found for this email: " + email);
        }
        return createAndStoreOtp(email);
    }
    public String generateAdminForgottenPasswordOTP(String adminEmail){
        if (adminRepository.findAdminByAdminEmail(adminEmail).isEmpty()){
            throw new BadRequestException("No admin found for this email: " + adminEmail);
        }
        return createAndStoreOtp(adminEmail);
    }

    public String generateEmailChangeOTP(String email){
        if (userRepository.findByEmail(email).isEmpty()){
            throw new BadRequestException("No user found for this email: " + email);
        }
        return createAndStoreOtp(email);
    }

    public String generateAdminEmailChangeOTP(String adminEmail){
        if (adminRepository.findAdminByAdminEmail(adminEmail).isEmpty()){
            throw new BadRequestException("No admin found for this email: " + adminEmail);
        }
        return createAndStoreOtp(adminEmail);
    }

    public String generateRecoveryOTP(String email){
        if (userRepository.findAnyByEmailIncludingDeleted(email).isEmpty()){
            throw new BadRequestException("No user found for this email: " + email);
        }
        return createAndStoreOtp(email);
    }

    public String generateAdminRecoveryOTP(String adminEmail){
        if (adminRepository.findAnyByAdminEmailIncludingDeleted(adminEmail).isEmpty()){
            throw new BadRequestException("No user found for this email: " + adminEmail);
        }
        return createAndStoreOtp(adminEmail);
    }

    public String refreshRegistrationOTP(String email){
        return generateRegistrationOTP(email);
    }

    public String refreshAdminRegistrationOTP(String adminEmail){
        return generateAdminRegistrationOTP(adminEmail);
    }

    public String refreshPasswordOTP(String email){
        return generateForgottenPasswordOTP(email);
    }

    public String refreshAdminPasswordOTP(String adminEmail){
        return generateAdminForgottenPasswordOTP(adminEmail);
    }

    public String refreshEmailChangeOTP(String email){
        return generateEmailChangeOTP(email);
    }

    public String refreshAdminEmailChangeOTP(String adminEmail){
        return generateAdminEmailChangeOTP(adminEmail);
    }

    public String refreshRecoveryOTP(String email){
        return generateRecoveryOTP(email);
    }

    public String refreshAdminRecoveryOTP(String adminEmail){
        return generateAdminRecoveryOTP(adminEmail);
    }

    public boolean validateRegistrationOTP(String otp, String email){
        return validateOtp(otp, email);
    }

    public boolean validateAdminRegistrationOTP(String otp, String adminEmail){
        return validateOtp(otp, adminEmail);
    }

    public boolean validatePasswordOTP(String otp, String email){
        return validateOtp(otp, email);
    }

    public boolean validateAdminPasswordOTP(String otp, String adminEmail){
        return validateOtp(otp, adminEmail);
    }

    public boolean validateEmailChangeOTP(String otp, String email){return validateOtp(otp, email);}

    public boolean validateAdminEmailChangeOTP(String otp, String adminEmail) {return validateOtp(otp, adminEmail);}

    public boolean validateRecoveryOTP(String otp, String email) {return validateOtp(otp, email);}

    public boolean validateAdminRecoveryOTP(String otp, String adminEmail) {return validateOtp(otp, adminEmail);}


    public void clearOtp(String email){
        redisTemplate.delete(OTP_KEY + email);
        redisTemplate.delete(ATTEMPT_KEY + email);
    }

    private String hashOtp(String otp){
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(md.digest(otp.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    private boolean constantTimeEquals(String a, String b){
        if (a == null || b == null || a.length() != b.length()){
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }

    private String createAndStoreOtp(String email){
        checkCooldown(email);

        String otp = String.valueOf(new SecureRandom().nextInt(900000) + 100000);
        redisTemplate.opsForValue().set(OTP_KEY + email, hashOtp(otp), Duration.ofMinutes(OTP_EXPIRY_MINUTES));
        redisTemplate.opsForValue().set(COOLDOWN_KEY + email, "true", Duration.ofSeconds(OTP_COOLDOWN_SECONDS));
        redisTemplate.opsForValue().set(ATTEMPT_KEY + email, "0", Duration.ofMinutes(OTP_EXPIRY_MINUTES));

        return otp;
    }

    private void checkCooldown(String email){
        if (redisTemplate.hasKey(COOLDOWN_KEY + email)){
            throw new BadRequestException("OTP was recently sent. Please wait before refreshing");
        }
    }

    private boolean validateOtp(String otp, String email){
        String storedHash = (String) redisTemplate.opsForValue().get(OTP_KEY + email);
        if (Objects.isNull(storedHash)){
            return false;
        }
        // Checks attempts
        Long attempts = redisTemplate.opsForValue().increment(ATTEMPT_KEY + email);
        if (Objects.nonNull(attempts) && attempts > MAX_ATTEMPTS){
            clearOtp(email);
            throw new BadRequestException("Too many failed attempts. Please request a new OTP");
        }
        //Checks validity
        boolean isValid = constantTimeEquals(storedHash, hashOtp(otp));
        if (isValid) {
            clearOtp(email);
            redisTemplate.delete(ATTEMPT_KEY + email);
            return true;
        }
        return false;
    }


}
