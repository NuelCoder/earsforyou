package com.therapy.earsforyou.service.PENDINGADMIN;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadInputException;
import com.therapy.earsforyou.model.dtos.EmailEvent;
import com.therapy.earsforyou.model.dtos.PendingAdminDTO;
import com.therapy.earsforyou.model.entities.PendingAdmin;
import com.therapy.earsforyou.repositories.PendingAdminRepository;
import com.therapy.earsforyou.service.OTP.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PendingAdminService {
    private final PendingAdminRepository pendingAdminRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;


    public PendingAdmin registerAdmin(PendingAdminDTO pendingAdminDTO){
        if (pendingAdminRepository.findByAdminEmail(pendingAdminDTO.getAdminEmail()).isPresent()){
            throw new BadInputException("User with this email:" + pendingAdminDTO.getAdminEmail() + "already exists");
        }
        validateInput(pendingAdminDTO);

        PendingAdmin pendingAdmin = new PendingAdmin();
        pendingAdmin.setAdminName(pendingAdminDTO.getAdminName());
        pendingAdmin.setAdminEmail(pendingAdminDTO.getAdminEmail());
        pendingAdmin.setAdminPassword(passwordEncoder.encode(pendingAdminDTO.getAdminPassword()));
        pendingAdmin.setRole(Role.PENDING);

        PendingAdmin savedAdmin = pendingAdminRepository.save(pendingAdmin);

        String otp = otpService.generateAdminRegistrationOTP(pendingAdminDTO.getAdminEmail());
        EmailEvent event = new EmailEvent(
                pendingAdminDTO.getAdminEmail(),
                "Welcome to EarsForYou - Verification Code",
                "Your OTP for registration is: " + otp,
                "REGISTRATION"
        );
        kafkaTemplate.send("email-topic", event);

        return savedAdmin;
    }


    private void validateInput(PendingAdminDTO pendingAdminDTO){
        if (!isValidPassword(pendingAdminDTO.getAdminPassword()))throw new BadInputException("Invalid Password");
        if (!isValidEmail(pendingAdminDTO.getAdminEmail()))throw new BadInputException("Invalid Email");
    }

    private boolean isValidEmail(String email){
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
        return Objects.nonNull(email) && email.matches(emailRegex);
    }

    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&.\\-_#])[A-Za-z0-9@$!%*&?.\\-_#]{8,}$"
    );

    private boolean isValidPassword(String password) {
        return Objects.nonNull(password) && PASSWORD_PATTERN.matcher(password).matches();
    }
}

