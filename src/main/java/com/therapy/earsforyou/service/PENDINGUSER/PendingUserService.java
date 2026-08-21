package com.therapy.earsforyou.service.PENDINGUSER;

import com.therapy.earsforyou.enums.Generation;
import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadInputException;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.EmailEvent;
import com.therapy.earsforyou.model.dtos.PendingUserDTO;
import com.therapy.earsforyou.model.entities.PendingUser;
import com.therapy.earsforyou.repositories.PendingUserRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import com.therapy.earsforyou.service.OTP.OtpService;
import com.therapy.earsforyou.utils.GenerationCalculator;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PendingUserService {
    private final PendingUserRepository pendingUserRepository;
    private final UserRepository userRepository;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;

    @Transactional
    public PendingUser registerUser(PendingUserDTO pendingUserDTO){
        if (userRepository.findByEmail(pendingUserDTO.getEmail()).isPresent()){
            throw new BadRequestException("User with this email: " + pendingUserDTO.getEmail() + " already exists");
        }
        if (pendingUserRepository.findByEmail(pendingUserDTO.getEmail()).isPresent()){
                throw new BadInputException("Pending user with this email: " + pendingUserDTO.getEmail() + " already exists");
        }
        validateInput(pendingUserDTO);

        Generation calculatedGeneration = GenerationCalculator.determineGeneration(pendingUserDTO.getDateOfBirth());

        PendingUser pendingUser = new PendingUser();
        pendingUser.setName(pendingUserDTO.getName());
        pendingUser.setEmail(pendingUserDTO.getEmail());
        pendingUser.setGender(pendingUserDTO.getGender());
        pendingUser.setDateOfBirth(pendingUserDTO.getDateOfBirth());
        pendingUser.setPassword(passwordEncoder.encode(pendingUserDTO.getPassword()));
        pendingUser.setRole(Role.PENDING);
        pendingUser.setCountry(pendingUserDTO.getCountry());
        pendingUser.setGeneration(calculatedGeneration);
        pendingUser.setEmploymentStatus(pendingUserDTO.getEmploymentStatus());
        pendingUser.setMaritalStatus(pendingUserDTO.getMaritalStatus());

        PendingUser savedUser = pendingUserRepository.save(pendingUser);

        String otp = otpService.generateRegistrationOTP(pendingUserDTO.getEmail());
        EmailEvent event = new EmailEvent(
                pendingUserDTO.getEmail(),
                "Welcome to EarsForYou - Verification Code",
                "Your OTP for registration is: " + otp,
                "REGISTRATION"
        );
        kafkaTemplate.send("email-topic", event);

        return savedUser;
    }

    private void validateInput(PendingUserDTO pendingUserDTO){
        if (!isValidPassword(pendingUserDTO.getPassword()))throw new BadInputException("Invalid Password");
        if (!isValidEmail(pendingUserDTO.getEmail()))throw new BadInputException("Invalid Email");
        if (!isValidGender(pendingUserDTO.getGender()))throw new BadInputException("Invalid Gender");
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

    private boolean isValidGender(String gender){
        return gender != null && gender.matches("(?i)Male|Female|Other|M|F|O");
    }
}
