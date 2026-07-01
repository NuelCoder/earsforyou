package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.*;
import com.therapy.earsforyou.model.entities.Notification;
import com.therapy.earsforyou.model.entities.PendingUser;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.NotificationRepository;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.NOTIFICATIONS.NotificationService;
import com.therapy.earsforyou.service.PENDINGUSER.PendingUserService;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import com.therapy.earsforyou.service.USER.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final PendingUserService pendingUserService;
    private final UserService userService;
    private final SystemConfigurationService configService;
    private final NotificationRepository notificationRepository;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.cookie.secure:false}")
    private boolean isCookieSecure;

    @Value("${app.cookie.same-site:Lax}")
    private String cookieSameSite;

    @PostMapping("/register-user")
    public ResponseEntity<Map<String,Object>> registerUser(@Valid  @RequestBody PendingUserDTO pendingUserDTO){
        PendingUser pendingUser = pendingUserService.registerUser(pendingUserDTO);
        UserProfileResponse profileResponse = UserProfileResponse.builder()
                .userId(pendingUser.getPendingUserId())
                .name(pendingUser.getName())
                .email(pendingUser.getEmail())
                .gender(pendingUser.getGender())
                .country(pendingUser.getCountry())
                .dateOfBirth(pendingUser.getDateOfBirth())
                .generation(pendingUser.getGeneration())
                .maritalStatus(pendingUser.getMaritalStatus())
                .employmentStatus(pendingUser.getEmploymentStatus())
                .role(pendingUser.getRole())
                .createdAt(pendingUser.getCreatedAt())
                .build();

        Map<String,Object> response = new HashMap<>();
        response.put("message", "Profile has been filled");
        response.put("pending", profileResponse);
        response.put("alert", "OTP has been sent to: "+ pendingUserDTO.getEmail());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-user")
    public ResponseEntity<Map<String, Object>> verifyUser(@Valid @RequestBody OtpVerificationRequest request) {

        // 1. Validate OTP and register user
        userService.verifyOtpAndRegisterUser(request);

        // 2. Generate both tokens
        String token = jwtUtil.generateToken(request.getEmail());
        String refreshToken = refreshTokenService.createRefreshToken(request.getEmail());

        // 3. 🚨 Package the refresh token into the secure cookie
        ResponseCookie refreshCookie = generateSecureCookie(refreshToken);

        // 4. Build the JSON response (Message + Access Token ONLY)
        Map<String, Object> response = new HashMap<>();
        response.put("message", "OTP has been verified and registration is successful");
        response.put("token", token);
        // 🚨 The refreshToken is explicitly excluded from this map!

        // 5. Send the cookie in the Headers, and the map in the Body
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getUser(){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userService.getUserProfile(currentEmail);
        UserProfileResponse profileResponse = UserProfileResponse.builder()
                .userId(user.getUserId())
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

        return ResponseEntity.ok(profileResponse);
    }

    @DeleteMapping("/me")
    public ResponseEntity<Map<String,Object>> deleteUser (){

        String currentEmail= SecurityContextHolder.getContext().getAuthentication().getName();

        userService.deleteUserProfile(currentEmail);

        Map<String,Object> response = new HashMap<>();

        response.put("message", "Account successfully deleted. We are sad to see you go");

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me")
    public ResponseEntity<Map<String,Object>> updateUser(@Valid @RequestBody UpdateUser updateUser){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        User updatedUser = userService.updateUserProfile(currentEmail, updateUser);

        UserProfileResponse profileResponse = UserProfileResponse.builder()
                .userId(updatedUser.getUserId())
                .name(updatedUser.getName())
                .email(updatedUser.getEmail())
                .gender(updatedUser.getGender())
                .dateOfBirth(updatedUser.getDateOfBirth())
                .generation(updatedUser.getGeneration())
                .maritalStatus(updatedUser.getMaritalStatus())
                .employmentStatus(updatedUser.getEmploymentStatus())
                .role(updatedUser.getRole())
                .createdAt(updatedUser.getCreatedAt())
                .build();

        Map<String, Object> response = new HashMap<>();

        response.put("message", "Your details have been updated");

        response.put("user",profileResponse);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-password/initiate")
    public ResponseEntity<Map<String, Object>> initiatePasswordChange(@Valid @RequestBody PasswordChangeRequest request) {

        userService.initiatePasswordChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your email to authorize this password change.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-password/verify")
    public ResponseEntity<Map<String, Object>> verifyPasswordChange(@Valid @RequestBody PasswordVerificationRequest request) {

        userService.validatePasswordChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your password has been successfully updated.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-email/initiate")
    public ResponseEntity<Map<String, Object>> initiateEmailChange(@Valid @RequestBody EmailChangeRequest request) {

        userService.initiateEmailChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your NEW email address for verification.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-email/verify")
    public ResponseEntity<Map<String, Object>> verifyEmailChange(@Valid @RequestBody EmailVerificationRequest request) {

        userService.validateEmailChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your email address has been successfully updated. Please log in again with your new email.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-registration-otp")
    public ResponseEntity<Map<String, Object>> resendRegistrationOtp(@RequestParam String email) {

        userService.resendRegistrationOtp(email);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-recovery-otp")
    public ResponseEntity<Map<String, Object>> resendRecoveryOtp(@RequestParam String email) {

        userService.resendRecoveryOTP(email);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }


    @PostMapping("/resend-password-change-otp")
    public ResponseEntity<Map<String, Object>> resendPasswordChangeOtp() {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        userService.resendPasswordChangeOTP(email);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-email-change-otp")
    public ResponseEntity<Map<String, Object>> resendEmailOtp() {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();

        userService.resendEmailChangeOTP(email);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<Notification>> getMyNotifications(
            @AuthenticationPrincipal User currentUser) {

        List<Notification> alerts = notificationRepository
                .findByUserOrderByCreatedAtDesc(currentUser);

        return ResponseEntity.ok(alerts);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount(
            @AuthenticationPrincipal User currentUser) {

        long unread = notificationRepository.countByUserAndIsReadFalse(currentUser);
        return ResponseEntity.ok(unread);
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable Long notificationId,
            @AuthenticationPrincipal User currentUser) {

        notificationRepository.findById(notificationId).ifPresent(notification -> {
            if (notification.getUser().getUserId().equals(currentUser.getUserId())) {
                notification.setRead(true);
                notificationRepository.save(notification);
            }
        });

        return ResponseEntity.ok().build();
    }

    private ResponseCookie generateSecureCookie(String refreshToken) {
        long durationDays = Long.parseLong(configService.getSetting("jwt_refresh_expiry_days", "7"));
        long maxAgeSeconds = durationDays * 24 * 60 * 60;

        return ResponseCookie.from("user_refresh_token", refreshToken)
                .httpOnly(true)
                .secure(isCookieSecure)
                .sameSite(cookieSameSite)
                .path("/") // 🚨 Fixed the path to match the class mapping!
                .maxAge(maxAgeSeconds)
                .build();
    }
}

