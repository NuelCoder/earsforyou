package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.*;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.ADMIN.AdminService;
import com.therapy.earsforyou.service.LOGIN.AdminLoginService;
import com.therapy.earsforyou.service.LOGIN.UserLoginService;
import com.therapy.earsforyou.service.LOGOUT.LogoutService;
import com.therapy.earsforyou.service.OTP.OtpService;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import com.therapy.earsforyou.service.USER.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AdminLoginService adminLoginService;
    private final UserLoginService userLoginService;
    private final SystemConfigurationService configService;
    private final OtpService otpService;
    private final LogoutService logoutService;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final UserService userService;
    private final AdminService adminService;

    @Value("${app.cookie.secure:false}")
    private boolean isCookieSecure;

    @Value("${app.cookie.same-site:Lax}")
    private String cookieSameSite;

    @PostMapping("/user-login")
    public ResponseEntity<LoginResponse> userLogin(@Valid @RequestBody LoginRequest request) {
        AuthTokens tokens = userLoginService.loginUser(request);
        ResponseCookie refreshCookie = generateSecureCookie("user_refresh_token",tokens.refreshToken());
        userService.recordUserActivity(request.getUsername());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString()) // Cookie goes in Headers
                .body(new LoginResponse(tokens.accessToken()));
    }

    @PostMapping("/admin-login")
    public ResponseEntity<LoginResponse> adminLogin(@Valid @RequestBody LoginRequest request) {
        AuthTokens tokens = adminLoginService.loginAdmin(request);
        ResponseCookie refreshCookie = generateSecureCookie("admin_refresh_token",tokens.refreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString()) // Cookie goes in Headers
                .body(new LoginResponse(tokens.accessToken()));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> userForgotPassword(@RequestBody Map<String, String> request) {

        userService.initiateForgotPassword(request.get("email"));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your inbox.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/forgot-admin-password")
    public ResponseEntity<Map<String,Object>> adminForgotPassword(@RequestBody Map<String, String> request){

        adminService.initiateAdminForgotPassword(request.get("adminEmail"));

        Map<String,Object> response = new HashMap<>();
        response.put("message", "An OTP has been sent to your inbox.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-forgotten-password-otp")
    public ResponseEntity<Map<String, Object>> resendForgottenPasswordOtp(@RequestBody Map<String, String> request) {

        userService.resendForgotPasswordOTP(request.get("email"));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/resend-admin-forgotten-password-otp")
    public ResponseEntity<Map<String, Object>> resendAdminForgottenPasswordOtp(@RequestBody Map<String, String> request) {

        adminService.resendAdminForgotPasswordOTP(request.get("adminEmail"));

        Map<String, Object> response = new HashMap<>();
        response.put("message", "A fresh OTP has been sent to your email.");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> userResetPassword(@Valid @RequestBody PasswordVerificationRequest request) {

        userService.resetForgottenPassword(request);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Your password has been successfully reset. You can now log in.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-admin-password")
    public ResponseEntity<Map<String, Object>> adminResetPassword(@Valid @RequestBody PasswordVerificationRequest request){
        adminService.resetAdminForgottenPassword(request);

        Map<String,Object> response = new HashMap<>();
        response.put("message", "Your password has been successfully reset. You can now log in.");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/user-refresh")
    public ResponseEntity<LoginResponse> refreshUserToken(
            @CookieValue(name = "user_refresh_token", required = false) String incomingRefreshToken) throws BadRequestException {

        // 1. Pass the cookie and explicitly demand the USER role
        String newAccessToken = refreshTokenService.processRefreshToken(incomingRefreshToken, Role.USER);

        // 2. Return the brand new 15-minute token
        return ResponseEntity.ok(new LoginResponse(newAccessToken));
    }

    @PostMapping("/admin-refresh")
    public ResponseEntity<LoginResponse> refreshAdminToken(
            @CookieValue(name = "admin_refresh_token", required = false) String incomingRefreshToken) throws BadRequestException {

        // 1. Pass the cookie and explicitly demand the ADMIN role
        String newAccessToken = refreshTokenService.processRefreshToken(incomingRefreshToken, Role.ADMIN);

        // 2. Return the brand new 15-minute token
        return ResponseEntity.ok(new LoginResponse(newAccessToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(@RequestHeader("Authorization") String authHeader,
                                                      @CookieValue(name = "user_refresh_token", required = false) String userRefreshToken,
                                                      @CookieValue(name = "admin_refresh_token", required = false) String adminRefreshToken) {

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BadRequestException("Missing or invalid Authorization header");
        }

        String jwt = authHeader.substring(7);
        long expiry = jwtUtil.getExpiryDate(jwt);
        logoutService.logout(jwt, expiry);

        if (userRefreshToken != null) refreshTokenService.revokeSingleToken(userRefreshToken);
        if (adminRefreshToken != null) refreshTokenService.revokeSingleToken(adminRefreshToken);

        // 🚨 Kill both potential cookies immediately
        ResponseCookie clearUser = buildClearCookie("user_refresh_token");
        ResponseCookie clearAdmin = buildClearCookie("admin_refresh_token");

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Logout successful.");

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearUser.toString())
                .header(HttpHeaders.SET_COOKIE, clearAdmin.toString())
                .body(response);
    }

    private ResponseCookie generateSecureCookie(String cookieName, String refreshToken) {
        long durationDays = Long.parseLong(configService.getSetting("jwt_refresh_expiry_days", "7"));
        long maxAgeSeconds = durationDays * 24 * 60 * 60;

        return ResponseCookie.from(cookieName, refreshToken)
                .httpOnly(true)
                .secure(isCookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }

    // 🚨 Helper for clearing
    private ResponseCookie buildClearCookie(String name) {
        return ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(isCookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(0)
                .build();
    }
}
