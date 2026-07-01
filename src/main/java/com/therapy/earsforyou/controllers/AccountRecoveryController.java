package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.AuthTokens;
import com.therapy.earsforyou.model.dtos.LoginResponse;
import com.therapy.earsforyou.service.LOGIN.AccountRecoveryService;
import com.therapy.earsforyou.service.LOGIN.AdminAccountRecoveryService;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/recovery")
@RequiredArgsConstructor
public class AccountRecoveryController {
    private final AccountRecoveryService accountRecoveryService;
    private final AdminAccountRecoveryService adminAccountRecoveryService;
    private final SystemConfigurationService configService;

    @PostMapping("/initiate")
    public ResponseEntity<Map<String, String>> initiateAccountRecovery(@RequestParam String email) {
        accountRecoveryService.initiateRecovery(email);

        return ResponseEntity.ok(Map.of(
                "message", "If an account exists, a recovery OTP has been sent to your email."
        ));
    }

    @PostMapping("/confirm")
    public ResponseEntity<LoginResponse> confirmAccountRecovery(
            @RequestParam String email,
            @RequestParam String otp) {

        AuthTokens tokens = accountRecoveryService.confirmRecovery(email, otp);

        ResponseCookie refreshCookie = generateSecureCookie(tokens.refreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(new LoginResponse(tokens.accessToken()));
    }

    @PostMapping("/admin/initiate")
    public ResponseEntity<Map<String, String>> initiateAdminAccountRecovery(@RequestParam String adminEmail) {
        adminAccountRecoveryService.initiateRecovery(adminEmail);

        return ResponseEntity.ok(Map.of(
                "message", "If an account exists, a recovery OTP has been sent to your email."
        ));
    }

    @PostMapping("/admin/confirm")
    public ResponseEntity<LoginResponse> confirmAdminAccountRecovery(
            @RequestParam String adminEmail,
            @RequestParam String otp) {

        AuthTokens tokens = adminAccountRecoveryService.confirmRecovery(adminEmail, otp);

        ResponseCookie refreshCookie = generateSecureCookie(tokens.refreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(new LoginResponse(tokens.accessToken()));
    }

    private ResponseCookie generateSecureCookie(String refreshToken) {
        long durationDays = Long.parseLong(configService.getSetting("jwt_refresh_expiry_days", "7"));
        long maxAgeSeconds = durationDays * 24 * 60 * 60;

        return ResponseCookie.from("refresh_token", refreshToken)
                .httpOnly(true)
                .secure(true)
                .path("/api/v1/auth/refresh") // 🚨 Fixed the path to match the class mapping!
                .maxAge(maxAgeSeconds)
                .sameSite("Strict")
                .build();
    }
}
