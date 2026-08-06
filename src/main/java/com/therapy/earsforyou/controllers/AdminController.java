package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.*;
import com.therapy.earsforyou.model.entities.Admin;
import com.therapy.earsforyou.model.entities.EmergencyResource;
import com.therapy.earsforyou.model.entities.PendingAdmin;
import com.therapy.earsforyou.model.entities.SystemAuditLogs;
import com.therapy.earsforyou.repositories.SystemAuditLogRepository;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.ADMIN.AdminAnalyticsService;
import com.therapy.earsforyou.service.ADMIN.AdminService;
import com.therapy.earsforyou.service.EMERGENCYRESOURCE.EmergencyResourceService;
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
    private final SystemConfigurationService configService;
    private final EmergencyResourceService emergencyResourceService;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final AdminAnalyticsService adminAnalyticsService;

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
    public ResponseEntity<Map<String, Object>> resendAdminRegistrationOtp(@RequestBody Map<String, String> request) {

        adminService.resendAdminRegistrationOtp(request.get("adminEmail"));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-recovery-otp")
    public ResponseEntity<Map<String, Object>> resendAdminRecoveryOtp(@RequestBody Map<String, String> request) {

        adminService.resendAdminRecoveryOTP(request.get("adminEmail"));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-password-change-otp")
    public ResponseEntity<Map<String, Object>> resendAdminPasswordChangeOtp() {

        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.resendAdminPasswordChangeOTP(adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-email-change-otp")
    public ResponseEntity<Map<String, Object>> resendAdminEmailOtp() {

        String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.resendAdminEmailChangeOTP(adminEmail);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/change-admin-password/initiate")
    public ResponseEntity<Map<String, Object>> initiateAdminPasswordChange(@Valid @RequestBody PasswordChangeRequest request) {

        adminService.initiateAdminPasswordChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your email to authorize this password change.");
        return ResponseEntity.ok(response);
    }
    @PostMapping("/change-admin-password/verify")
    public ResponseEntity<Map<String, Object>> verifyAdminPasswordChange(@Valid @RequestBody PasswordVerificationRequest request) {

        adminService.validateAdminPasswordChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your password has been successfully updated.");
        return ResponseEntity.ok(response);
    }
    @PostMapping("/change-admin-email/initiate")
    public ResponseEntity<Map<String, Object>> initiateAdminEmailChange(@Valid @RequestBody AdminEmailChangeRequest request) {

        adminService.initiateAdminEmailChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your NEW email address for verification.");
        return ResponseEntity.ok(response);
    }
    @PostMapping("/change-admin-email/verify")
    public ResponseEntity<Map<String, Object>> verifyAdminEmailChange(@Valid @RequestBody AdminEmailVerificationRequest request) {

        adminService.validateAdminEmailChange(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your email address has been successfully updated. Please log in again with your new email.");
        return ResponseEntity.ok(response);
    }

    //1
    @PostMapping("/users/failover/registration-otp")
    public ResponseEntity<Map<String, Object>> failoverRegistrationOtp(@RequestBody Map<String, String> request) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserRegistration(request.get("userEmail"), currentEmail);

        return ResponseEntity.ok(Map.of(
                "message", "Registration failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PostMapping("/users/failover/password-otp")
    public ResponseEntity<Map<String, Object>> failoverPasswordOtp(@RequestBody Map<String, String> request) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserForgottenPass(request.get("userEmail"),currentEmail);
        return ResponseEntity.ok(Map.of(
                "message", "Password change failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PostMapping("/users/failover/email-otp")
    public ResponseEntity<Map<String, Object>> failoverEmailOtp(@RequestBody Map<String, String> request) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserEmailChange(request.get("userEmail"),currentEmail);
        return ResponseEntity.ok(Map.of(
                "message", "Email failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PostMapping("/users/failover/password-change-otp")
    public ResponseEntity<Map<String, Object>> failoverPasswordChangeOtp(@RequestBody Map<String, String> request) {
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        String otp = adminService.adminGenerateManualOtpForUserPasswordChange(request.get("userEmail"),currentEmail);
        return ResponseEntity.ok(Map.of(
                "message", "Password change failover OTP generated successfully.",
                "otp", otp
        ));
    }

    //1
    @PutMapping("/users/change-email")
    public ResponseEntity<Map<String, String>> adminChangeUserEmail(@RequestBody Map<String, String> request) {

        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.adminOverrideUserEmail(request.get("currentEmail"), request.get("newEmail"), currentAdminEmail);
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
    public ResponseEntity<Map<String, String>> suspendUser(@RequestBody Map<String, String> request) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.toggleUserSuspension(request.get("userEmail"), true, currentAdminEmail);

        return ResponseEntity.ok(Map.of("message", "User account has been successfully suspended."));
    }

    //1
    @PutMapping("/users/reactivate")
    public ResponseEntity<Map<String, String>> reactivateUser(@RequestBody Map<String, String> request) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        adminService.toggleUserSuspension(request.get("userEmail"), false, currentAdminEmail);

        return ResponseEntity.ok(Map.of("message", "User account has been successfully reactivated."));
    }

    @GetMapping("/emergency/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EmergencyDashboardResponse> getEmergencyDashboard() {
        return ResponseEntity.ok(emergencyResourceService.getDashboardData());
    }

    @PostMapping("/resources")
    public ResponseEntity<EmergencyDashboardResponse.ResourceDTO> createResource(@Valid @RequestBody EmergencyDashboardResponse.ResourceDTO resource) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        EmergencyDashboardResponse.ResourceDTO saved = emergencyResourceService.addResource(resource, currentAdminEmail);
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/resources")
    public ResponseEntity<List<EmergencyResource>> getAllResources() {
        return ResponseEntity.ok(emergencyResourceService.getAllEmergencyResources());
    }

    @PutMapping("/resources/{id}")
    public ResponseEntity<EmergencyDashboardResponse.ResourceDTO> updateResource(
            @PathVariable Long id,
            @Valid @RequestBody EmergencyDashboardResponse.ResourceDTO resource) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        EmergencyDashboardResponse.ResourceDTO updated = emergencyResourceService.updateEmergencyResource(id, resource, currentAdminEmail);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/resources/{id}")
    public ResponseEntity<Map<String, String>> deleteResource(@PathVariable Long id) {
        String currentAdminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
        emergencyResourceService.deleteEmergencyResource(id, currentAdminEmail);
        return ResponseEntity.ok(Map.of("message", "Emergency resource deleted successfully."));
    }

    @GetMapping("/users")
    //Endpoint for User Management Dashboard
    public ResponseEntity<UserManagementResponseDTO> getDashboardUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        UserManagementResponseDTO response = adminService.getFilteredData(
                search, status, page, size
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/anaytics")
    @PreAuthorize("hasRole('ADMIN')")
    //Endpoint for the Analytics dashboard
    public ResponseEntity<AdminAnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(adminAnalyticsService.getDashboardAnalytics());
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
