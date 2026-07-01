package com.therapy.earsforyou.service.ADMIN;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.*;
import com.therapy.earsforyou.model.entities.*;
import com.therapy.earsforyou.repositories.*;
import com.therapy.earsforyou.repositories.specifications.UserSpecification;
import com.therapy.earsforyou.security.RedisSecurityCache;
import com.therapy.earsforyou.service.OTP.OtpService;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final AdminRepository adminRepository;
    private final PendingAdminRepository pendingAdminRepository;
    private final UserRepository userRepository;
    private final PendingUserRepository pendingUserRepository;
    private final RedisSecurityCache redisSecurityCache;
    private final SystemAuditLogRepository systemAuditLogRepository;
    private final EmergencyResourceRepository emergencyResourceRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final RefreshTokenService refreshTokenService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final KafkaTemplate<String, EmailEvent> kafkaTemplate;

    @Transactional
    public void verifyOtpAndRegisterUser(OtpVerificationRequest request) {
        long currentAdminCount = adminRepository.count();
        if (currentAdminCount >= 5) {
            throw new BadRequestException("Admin limit reached. System only supports maximum of 5 administrators.");
        }
        if (!otpService.validateAdminRegistrationOTP(request.getOtp(), request.getEmail())) {
            throw new BadRequestException("Invalid or Expired OTP");
        }
        PendingAdmin pendingAdmin = pendingAdminRepository.findByAdminEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("User with email " + request.getEmail() + " does not exist"));

        Admin admin = new Admin();
        admin.setAdminName(pendingAdmin.getAdminName());
        admin.setAdminEmail(pendingAdmin.getAdminEmail());
        admin.setAdminPassword(pendingAdmin.getAdminPassword());
        admin.setRole(Role.ADMIN);

        adminRepository.save(admin);
        pendingAdminRepository.delete(pendingAdmin);
        otpService.clearOtp(request.getEmail());
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Admin getAdminProfile(String adminEmail) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String loggedInEmail = authentication.getName();

        if (!loggedInEmail.equalsIgnoreCase(adminEmail)) {
            throw new AccessDeniedException("You can only view your details");
        }
        return adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("Admin does not exist"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void deleteAdminProfile(String adminEmail) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmail = authentication.getName();
        if (!loggedInEmail.equalsIgnoreCase(adminEmail)) {
            throw new AccessDeniedException("You can only delete your account");
        }
        Admin admin = adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("Admin does not exist"));

        admin.setActive(false);
        admin.setDeleted(true);
        adminRepository.save(admin);

        refreshTokenService.revokeAllSessions(adminEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public Admin updateAdminProfile(String adminEmail, UpdateAdmin updateAdmin) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String loggedInEmail = authentication.getName();

        if (!loggedInEmail.equalsIgnoreCase(adminEmail)) {
            throw new AccessDeniedException("You can only update your account");
        }

        List<String> forbiddenUpdates = new ArrayList<>();

        Admin admin = adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("Admin not found"));

        if (Objects.nonNull(updateAdmin.getAdminName())) {
            admin.setAdminName(updateAdmin.getAdminName());
        }

        if (Objects.nonNull(updateAdmin.getAdminEmail())) {
            forbiddenUpdates.add("email");
        }

        if (!forbiddenUpdates.isEmpty()) {
            throw new AccessDeniedException(
                    "You are not allowed to update these fields directly: " + String.join(", ", forbiddenUpdates)
            );
        }

        return adminRepository.save(admin);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void initiateAdminPasswordChange(PasswordChangeRequest passwordChangeRequest) {
        Admin admin = adminRepository.findAdminByAdminEmail(passwordChangeRequest.getEmail())
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        if (!passwordEncoder.matches(passwordChangeRequest.getOldPassword(), admin.getAdminPassword())) {
            throw new BadRequestException("Incorrect Old Password");
        }

        String otp = otpService.generateForgottenPasswordOTP(admin.getAdminEmail());

        EmailEvent event = new EmailEvent(
                admin.getAdminEmail(),
                "Ears For You: Secure Admin Password Change",
                "Hello " + admin.getAdminName() + ",\n\n" +
                        "You requested to change your password from your account settings. Here is your authorization OTP:\n\n" +
                        "🔑 " + otp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "ADMIN PASSWORD CHANGE"
        );
        kafkaTemplate.send("email-topic", event);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void validateAdminPasswordChange(PasswordVerificationRequest passwordVerificationRequest) {
        if (!otpService.validateAdminPasswordOTP(passwordVerificationRequest.getOtp(), passwordVerificationRequest.getEmail())) {
            throw new BadRequestException("Invalid or Expired OTP");
        }
        Admin admin = adminRepository.findAdminByAdminEmail(passwordVerificationRequest.getEmail())
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        if (passwordEncoder.matches(passwordVerificationRequest.getNewPassword(), passwordVerificationRequest.getOldPassword())) {
            throw new BadRequestException("This password is already in use");
        }
        admin.setAdminPassword(passwordEncoder.encode(passwordVerificationRequest.getNewPassword()));
        adminRepository.save(admin);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void initiateAdminEmailChange(AdminEmailChangeRequest adminEmailChangeRequest) {
        if (adminRepository.existsByAdminEmail(adminEmailChangeRequest.getNewAdminEmail())) {
            throw new BadRequestException("Email already in use");
        }

        String otp = otpService.generateAdminEmailChangeOTP(adminEmailChangeRequest.getNewAdminEmail());

        EmailEvent event = new EmailEvent(
                adminEmailChangeRequest.getNewAdminEmail(),
                "EarsForYou: Verify Your New Email Address",
                "Hello,\n\n" +
                        "You requested to change your EarsForYou account email to this address. Here is your verification OTP:\n\n" +
                        "🔑 " + otp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "ADMIN EMAIL CHANGE"
        );
        kafkaTemplate.send("email-topic", event);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void validateAdminEmailChange(AdminEmailVerificationRequest adminEmailVerificationRequest) {
        if (!otpService.validateAdminEmailChangeOTP(adminEmailVerificationRequest.getOtp(), adminEmailVerificationRequest.getNewAdminEmail())) {
            throw new BadRequestException("Invalid or Expired OTP");
        }
        Admin admin = adminRepository.findAdminByAdminEmail(adminEmailVerificationRequest.getOldAdminEmail())
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        admin.setAdminEmail(adminEmailVerificationRequest.getNewAdminEmail());
        adminRepository.save(admin);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void initiateAdminForgotPassword(String email) {
        Admin admin = adminRepository.findAdminByAdminEmail(email)
                .orElseThrow(() -> new BadRequestException("If this email is registered, an OTP will be sent."));

        String otp = otpService.generateAdminForgottenPasswordOTP(admin.getAdminEmail());

        EmailEvent event = new EmailEvent(
                admin.getAdminEmail(),
                "EarsForYou: Password Reset Request",
                "Hello " + admin.getAdminName() + ",\n\n" +
                        "You recently requested to reset your password. Here is your One-Time Password (OTP):\n\n" +
                        "🔑 " + otp + "\n\n" +
                        "If you did not make this request, you can safely ignore this email.\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "ADMIN PASSWORD CHANGE"
        );

        kafkaTemplate.send("email-topic", event);
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void resetAdminForgottenPassword(PasswordVerificationRequest request) {
        if (!otpService.validateAdminPasswordOTP(request.getOtp(), request.getEmail())) {
            throw new BadRequestException("Invalid or Expired OTP");
        }

        Admin admin = adminRepository.findAdminByAdminEmail(request.getEmail())
                .orElseThrow(() -> new BadRequestException("User does not exist"));

        if (passwordEncoder.matches(request.getNewPassword(), admin.getAdminPassword())) {
            throw new BadRequestException("Your new password cannot be the same as your current password");
        }

        admin.setAdminPassword(passwordEncoder.encode(request.getNewPassword()));
        adminRepository.save(admin);

        // Kicks out any potential hackers by invalidating existing sessions
        refreshTokenService.revokeAllSessions(admin.getAdminEmail());
    }


    public void resendAdminRegistrationOtp(String adminEmail) {
        PendingAdmin pendingAdmin = pendingAdminRepository.findByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("No pending registration found for this email. Please register first."));

        String newOtp = otpService.refreshAdminRegistrationOTP(adminEmail);

        EmailEvent event = new EmailEvent(
                adminEmail,
                "EarsForYou: Your New Registration Code",
                "Hello " + pendingAdmin.getAdminName() + ",\n\n" +
                        "You requested a new verification code. Here is your new One-Time Password (OTP):\n\n" +
                        "🔑 " + newOtp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "REGISTRATION"
        );

        kafkaTemplate.send("email-topic", event);
    }

    // 1. FORGOTTEN PASSWORD RESEND (Public - No @PreAuthorize)
    @Transactional
    public void resendAdminForgotPasswordOTP(String adminEmail) {
        Admin admin = adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("No admin found for this email"));

        String newOtp = otpService.refreshAdminPasswordOTP(adminEmail);

        EmailEvent event = new EmailEvent(
                adminEmail,
                "EarsForYou: Your New Password Reset Code",
                "Hello " + admin.getAdminName() + ",\n\n" +
                        "You requested a new verification code to reset your password. Here is your new One-Time Password (OTP):\n\n" +
                        "🔑 " + newOtp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "ADMIN_PASSWORD_RESET"
        );

        kafkaTemplate.send("email-topic", event);
    }

    // 2. PASSWORD CHANGE RESEND (Secured - Must be logged in)
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void resendAdminPasswordChangeOTP(String adminEmail) {
        Admin admin = adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("No admin found for this email"));

        String newOtp = otpService.refreshAdminPasswordOTP(adminEmail);

        EmailEvent event = new EmailEvent(
                adminEmail,
                "EarsForYou: Your New Password Change Code",
                "Hello " + admin.getAdminName() + ",\n\n" +
                        "You requested a new verification code to change your password from your account settings. Here is your new One-Time Password (OTP):\n\n" +
                        "🔑 " + newOtp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "ADMIN_PASSWORD_CHANGE"
        );

        kafkaTemplate.send("email-topic", event);
    }

    // 3. RECOVERY RESEND (Fixed the copy-paste bug in the email subject/body)
    @Transactional
    public void resendAdminRecoveryOTP(String adminEmail) {
        Admin admin  = adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("No admin found for this email"));

        String newOtp = otpService.refreshAdminRecoveryOTP(adminEmail);

        EmailEvent event = new EmailEvent(
                adminEmail,
                "EarsForYou: Your New Account Recovery Code", // 👈 Fixed Subject
                "Hello " + admin.getAdminName() + ",\n\n" +
                        "You requested a new verification code to recover your account. Here is your new One-Time Password (OTP):\n\n" + // 👈 Fixed Body
                        "🔑 " + newOtp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "ADMIN_RECOVERY"
        );

        kafkaTemplate.send("email-topic", event);
    }

    public void resendAdminEmailChangeOTP(String adminEmail) {
        Admin admin = adminRepository.findAdminByAdminEmail(adminEmail)
                .orElseThrow(() -> new BadRequestException("No admin found for this email"));

        String newOtp = otpService.refreshAdminEmailChangeOTP(adminEmail);

        EmailEvent event = new EmailEvent(
                adminEmail,
                "EarsForYou: Your New Email Change Code",
                "Hello " + admin.getAdminName() + ",\n\n" +
                        "You requested a new verification code. Here is your new One-Time Password (OTP):\n\n" +
                        "🔑 " + newOtp + "\n\n" +
                        "Warmly,\nThe EarsForYou Team",
                "EMAIL-CHANGE"
        );

        kafkaTemplate.send("email-topic", event);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void adminOverrideUserEmail(String userCurrentEmail, String newUserEmail, String adminEmail) {
        // 1. Verify the new email isn't already taken by someone else
        if (userRepository.findByEmail(newUserEmail).isPresent()) {
            throw new BadRequestException("The new email address is already registered to another account.");
        }

        // 2. Locate the targeted user
        User user = userRepository.findByEmail(userCurrentEmail)
                .orElseThrow(() -> new BadRequestException("User with the current email not found."));

        // 3. Update and commit changes
        user.setEmail(newUserEmail);
        userRepository.save(user);

        String targetDetails = "Changed " + userCurrentEmail + " to " + newUserEmail;
        logAdminAction(adminEmail, "CHANGED_USER_EMAIL", targetDetails);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public String adminGenerateManualOtpForUserRegistration(String userEmail, String adminEmail) {
        // 1. Verify the user actually exists
        PendingUser pendingUser = pendingUserRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found. Cannot generate OTP."));

        logAdminAction(adminEmail, "USER_REGISTRATION_OTP", userEmail);

        // 2. Return the OTP string so the Admin can read it out to the user manually
        return otpService.generateRegistrationOTP(userEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public String adminGenerateManualOtpForUserForgottenPass(String userEmail, String adminEmail) {
        // 1. Verify the user actually exists
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found. Cannot generate OTP."));

        logAdminAction(adminEmail, "FORGOTTEN_PASSWORD_OTP", userEmail);

        // 2. Return the OTP string so the Admin can read it out to the user manually
        return otpService.generateForgottenPasswordOTP(userEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public String adminGenerateManualOtpForUserEmailChange(String userEmail, String adminEmail) {
        // 1. Verify the user actually exists
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found. Cannot generate OTP."));

        logAdminAction(adminEmail, "EMAIL_CHANGE_OTP", userEmail);
        // 2. Return the OTP string so the Admin can read it out to the user manually
        return otpService.generateEmailChangeOTP(userEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public String adminGenerateManualOtpForUserPasswordChange(String userEmail, String adminEmail) {
        // 1. Verify the user actually exists
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found. Cannot generate OTP."));

        logAdminAction(adminEmail, "PASSWORD_CHANGE_OTP", userEmail);
        // 2. Return the OTP string so the Admin can read it out to the user manually
        return otpService.generateForgottenPasswordOTP(userEmail);

    }

    @PreAuthorize("hasRole('ADMIN')")
    public EmergencyResource addResource(EmergencyResource resource, String adminEmail) {
        EmergencyResource saved = emergencyResourceRepository.save(resource);
        logAdminAction(adminEmail, "ADDED_RESOURCE", saved.getName() + " (" + saved.getCountry() + ")");
        return saved;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<EmergencyResource> getAllEmergencyResources() {
        return emergencyResourceRepository.findAll();
    }

    @PreAuthorize("hasRole('ADMIN')")
    public EmergencyResource updateEmergencyResource(Long id, EmergencyResource updatedData, String currentAdminEmail) {
        EmergencyResource existing = emergencyResourceRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Resource not found."));

        existing.setName(updatedData.getName());
        existing.setContactInfo(updatedData.getContactInfo());
        existing.setResourceType(updatedData.getResourceType());
        existing.setCountry(updatedData.getCountry());

        EmergencyResource saved = emergencyResourceRepository.save(existing);

        logAdminAction(currentAdminEmail, "UPDATED_RESOURCE", "Resource ID: " + id);
        return saved;
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void deleteEmergencyResource(Long id, String currentAdminEmail) {
        EmergencyResource existing = emergencyResourceRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Resource not found."));

        String resourceName = existing.getName();
        emergencyResourceRepository.deleteById(id);

        logAdminAction(currentAdminEmail, "DELETED_RESOURCE", resourceName);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public void toggleUserSuspension(String userEmail, boolean suspend, String adminEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (user.isSuspended() == suspend) {
            String currentState = suspend ? "suspended" : "active";
            throw new BadRequestException("Action rejected: User account is already " + currentState + ".");
        }

        user.setSuspended(suspend);
        user.setAccountNonLocked(!suspend);
        userRepository.save(user);

        if (suspend) {
            refreshTokenService.revokeAllSessions(userEmail);
            redisSecurityCache.blockUser(userEmail);
            redisSecurityCache.setTokenCutoff(userEmail);
        }
        else {
            redisSecurityCache.unblockUser(userEmail);
        }

        String action = suspend ? "SUSPENDED_USER" : "REACTIVATED_USER";
        logAdminAction(adminEmail, action, userEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<SystemAuditLogs> getRecentAuditLogs() {
        return systemAuditLogRepository.findTop50ByOrderByTimestampDesc();
    }

    public void logAdminAction(String adminEmail, String action, String target) {
        SystemAuditLogs log = SystemAuditLogs.builder()
                .adminEmail(adminEmail)
                .action(action)
                .target(target)
                .build();
        systemAuditLogRepository.save(log);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UserManagementResponseDTO getFilteredData(String search, String status) {

        Specification<User> specification = UserSpecification.filterUsers(search, status);
        List<User> users = userRepository.findAll(specification);

        List<UserProfileResponse> filteredUsers = users.stream()
                .map(this::mapToProfileResponse)
                .collect(Collectors.toList());

        long totalUsers = userRepository.countByRole(Role.USER);
        long activeUsers = userRepository.countBySuspendedFalseAndRole(Role.USER);
        long suspendedUsers = userRepository.countBySuspendedTrueAndRole(Role.USER);

        return UserManagementResponseDTO.builder()
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .suspendedUsers(suspendedUsers)
                .users(filteredUsers)
                .build();
    }

    private UserProfileResponse mapToProfileResponse(User user) {
        return UserProfileResponse.builder()
                .name(user.getName())
                .email(user.getEmail())
                .gender(user.getGender())
                .country(user.getCountry())
                .dateOfBirth(user.getDateOfBirth())
                .generation(user.getGeneration())
                .maritalStatus(user.getMaritalStatus())
                .employmentStatus(user.getEmploymentStatus())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();

    }
}
