package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.dtos.*;
import com.therapy.earsforyou.model.entities.Admin;
import com.therapy.earsforyou.model.entities.EmergencyResource;
import com.therapy.earsforyou.model.entities.PendingAdmin;
import com.therapy.earsforyou.model.entities.SystemAuditLogs;
import com.therapy.earsforyou.repositories.SystemAuditLogRepository;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.ADMIN.AdminService;
import com.therapy.earsforyou.service.NOTIFICATIONS.NotificationService;
import com.therapy.earsforyou.service.PENDINGADMIN.PendingAdminService;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api/v1/admins")
@RequiredArgsConstructor
public class AdminController {
    private final PendingAdminService pendingAdminService;
    private final AdminService adminService;
    private final NotificationService notificationService;
    private final SystemConfigurationService configService;
    private final SystemAuditLogRepository systemAuditLogRepository;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    @Value("${app.cookie.secure:false}")
    private boolean isCookieSecure;

    @Value("${app.cookie.same-site:Lax}")
    private String cookieSameSite;

    @PostMapping("/register-admin")
    public ResponseEntity<Map<String,Object>> registerAdmin(@Valid  @RequestBody PendingAdminDTO pendingAdminDTO){
        PendingAdmin pendingAdmin = pendingAdminService.registerAdmin(pendingAdminDTO);
        AdminProfileResponse adminProfileResponse = AdminProfileResponse.builder()
                        .adminName(pendingAdmin.getAdminName())
                        .adminEmail(pendingAdmin.getAdminEmail())
                        .role(pendingAdmin.getRole())
                        .createdAt(LocalDateTime.now())
                .build();

        Map<String,Object> response = new HashMap<>();
        response.put("message", "Profile has been filled");
        response.put("pending", adminProfileResponse);
        response.put("alert", "OTP has been sent to: "+ pendingAdminDTO.getAdminEmail());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-admin")
    public ResponseEntity<Map<String, Object>> verifyAdmin(@Valid @RequestBody OtpVerificationRequest request) {

        // 1. Validate OTP and register admin
        adminService.verifyOtpAndRegisterUser(request);

        // 2. Generate both tokens
        String token = jwtUtil.generateToken(request.getEmail());
        String refreshToken = refreshTokenService.createRefreshToken(request.getEmail());

        // 3. 🚨 Package the refresh token into the secure cookie
        ResponseCookie refreshCookie = generateSecureCookie(refreshToken);

        // 4. Build the JSON response (Message + Access Token ONLY)
        Map<String, Object> response = new HashMap<>();
        response.put("message", "OTP has been verified and registration is successful");
        response.put("token", token);
        // 🚨 Excluded from JSON!

        // 5. Send both back to the browser
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<AdminProfileResponse> getAdmin(){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin admin = adminService.getAdminProfile(currentEmail);
        AdminProfileResponse adminProfileResponse = AdminProfileResponse.builder()
                .adminName(admin.getAdminName())
                .adminEmail(admin.getAdminEmail())
                .role(admin.getRole())
                .build();
        return ResponseEntity.ok(adminProfileResponse);
    }

    @DeleteMapping("/me")
    public ResponseEntity<Map<String,Object>> deleteAdmin(){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        adminService.deleteAdminProfile(currentEmail);
        Map<String,Object> response = new HashMap<>();
        response.put("message", "Account successfully deleted. We are sad to see you go");
        return ResponseEntity.ok(response);
    }

    @PutMapping("/me")
    public ResponseEntity<Map<String,Object>> updateAdmin(@Valid @RequestBody UpdateAdmin updateAdmin){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin updatedAdmin = adminService.updateAdminProfile(currentEmail,updateAdmin);
        AdminProfileResponse adminProfileResponse = AdminProfileResponse.builder()
                .adminName(updatedAdmin.getAdminName())
                .adminEmail(updatedAdmin.getAdminEmail())
                .role(updatedAdmin.getRole())
                .build();

        Map<String,Object> response = new HashMap<>();

        response.put("message", "Your details have been updated");

        response.put("admin",adminProfileResponse);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-registration-otp")
    public ResponseEntity<Map<String, Object>> resendRegistrationOtp(@RequestParam String adminEmail) {

        adminService.resendAdminRegistrationOtp(adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-recovery-otp")
    public ResponseEntity<Map<String, Object>> resendRecoveryOtp(@RequestParam String adminEmail) {

        adminService.resendAdminRecoveryOTP(adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-password-change-otp")
    public ResponseEntity<Map<String, Object>> resendPasswordChangeOtp() {

        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.resendAdminPasswordChangeOTP(adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-email-change-otp")
    public ResponseEntity<Map<String, Object>> resendEmailOtp() {

        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.resendAdminEmailChangeOTP(adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-admin-password/initiate")
    public ResponseEntity<Map<String, Object>> initiatePasswordChange(@Valid @RequestBody PasswordChangeRequest request) {

        adminService.initiateAdminPasswordChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your email to authorize this password change.");
        return ResponseEntity.ok(response);
    }
    @PostMapping("/change-admin-password/verify")
    public ResponseEntity<Map<String, Object>> verifyPasswordChange(@Valid @RequestBody PasswordVerificationRequest request) {

        adminService.validateAdminPasswordChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your password has been successfully updated.");
        return ResponseEntity.ok(response);
    }
    @PostMapping("/change-admin-email/initiate")
    public ResponseEntity<Map<String, Object>> initiateEmailChange(@Valid @RequestBody AdminEmailChangeRequest request) {

        adminService.initiateAdminEmailChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your NEW email address for verification.");
        return ResponseEntity.ok(response);
    }
    @PostMapping("/change-admin-email/verify")
    public ResponseEntity<Map<String, Object>> verifyEmailChange(@Valid @RequestBody AdminEmailVerificationRequest request) {

        adminService.validateAdminEmailChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your email address has been successfully updated. Please log in again with your new email.");
        return ResponseEntity.ok(response);
    }

    //1
    @PostMapping("/users/failover/registration-otp")
    public ResponseEntity<Map<String, Object>> failoverRegistrationOtp(@RequestParam String userEmail) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserRegistration(userEmail, currentEmail);

        return ResponseEntity.ok(Map.of(
                "message", "Registration failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PostMapping("/users/failover/password-otp")
    public ResponseEntity<Map<String, Object>> failoverPasswordOtp(@RequestParam String userEmail) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserForgottenPass(userEmail,currentEmail);
        return ResponseEntity.ok(Map.of(
                "message", "Password change failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PostMapping("/users/failover/email-otp")
    public ResponseEntity<Map<String, Object>> failoverEmailOtp(@RequestParam String userEmail) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserEmailChange(userEmail,currentEmail);
        return ResponseEntity.ok(Map.of(
                "message", "Email failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PostMapping("/users/failover/password-change-otp")
    public ResponseEntity<Map<String, Object>> failoverPasswordChangeOtp(@RequestParam String userEmail) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserPasswordChange(userEmail,currentEmail);
        return ResponseEntity.ok(Map.of(
                "message", "Password change failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PutMapping("/users/change-email")
    public ResponseEntity<Map<String, String>> adminChangeUserEmail(
            @RequestParam String currentEmail,
            @RequestParam String newEmail) {

        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.adminOverrideUserEmail(currentEmail, newEmail, currentAdminEmail);
        return ResponseEntity.ok(Map.of("message", "User email successfully updated from the admin panel."));
    }
    //1
    @GetMapping("/audit-logs")
    public ResponseEntity<List<SystemAuditLogs>> getSystemAuditLogs() {
        // Optional: You could verify the admin has a specific super-admin role here if needed
        List<SystemAuditLogs> logs = adminService.getRecentAuditLogs();
        return ResponseEntity.ok(logs);
    }

    //1
    @PutMapping("/users/suspend")
    public ResponseEntity<Map<String, String>> suspendUser(@RequestParam String userEmail) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.toggleUserSuspension(userEmail, true, currentAdminEmail);

        return ResponseEntity.ok(Map.of("message", "User account has been successfully suspended."));
    }

    //1
    @PutMapping("/users/reactivate")
    public ResponseEntity<Map<String, String>> reactivateUser(@RequestParam String userEmail) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.toggleUserSuspension(userEmail, false, currentAdminEmail);

        return ResponseEntity.ok(Map.of("message", "User account has been successfully reactivated."));
    }

    @PostMapping("/resources")
    public ResponseEntity<EmergencyResource> createResource(@Valid @RequestBody EmergencyResource resource) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        EmergencyResource saved = adminService.addResource(resource, currentAdminEmail);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/resources")
    public ResponseEntity<List<EmergencyResource>> getAllResources() {
        // Any logged-in admin can view the list of resources
        return ResponseEntity.ok(adminService.getAllEmergencyResources());
    }

    @PutMapping("/resources/{id}")
    public ResponseEntity<EmergencyResource> updateResource(
            @PathVariable Long id,
            @Valid @RequestBody EmergencyResource resource) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        EmergencyResource updated = adminService.updateEmergencyResource(id, resource, currentAdminEmail);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/resources/{id}")
    public ResponseEntity<Map<String, String>> deleteResource(@PathVariable Long id) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        adminService.deleteEmergencyResource(id, currentAdminEmail);
        return ResponseEntity.ok(Map.of("message", "Emergency resource deleted successfully."));
    }

    @GetMapping
    public ResponseEntity<UserManagementResponseDTO> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "ALL") String status) {

        return ResponseEntity.ok(adminService.getFilteredData(search, status));
    }

    @PostMapping("/broadcast")
    public ResponseEntity<String> sendBroadcast(@RequestBody BroadcastEventDTO request, @AuthenticationPrincipal Admin currentAdmin) {
        notificationService.triggerBroadcast(
                request.getTitle(),
                request.getMessage(),
                request.getSegment(),
                currentAdmin.getAdminEmail()
        );
        return ResponseEntity.ok("Broadcast successfully queued for distribution.");
    }

    private ResponseCookie generateSecureCookie(String refreshToken) {
        long durationDays = Long.parseLong(configService.getSetting("jwt_refresh_expiry_days", "7"));
        long maxAgeSeconds = durationDays * 24 * 60 * 60;

        return ResponseCookie.from("admin_refresh_token", refreshToken)
                .httpOnly(true)
                .secure(isCookieSecure)
                .sameSite(cookieSameSite)
                .path("/") // 🚨 Fixed the path to match the class mapping!
                .maxAge(maxAgeSeconds)
                .build();
    }

}
