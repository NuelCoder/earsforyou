package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.AuthTokens;
import com.therapy.earsforyou.model.dtos.LoginResponse;
import com.therapy.earsforyou.service.LOGIN.AccountRecoveryService;
import com.therapy.earsforyou.service.LOGIN.AdminAccountRecoveryService;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth/recovery")
@RequiredArgsConstructor
public class AccountRecoveryController {
    private final AccountRecoveryService accountRecoveryService;
    private final AdminAccountRecoveryService adminAccountRecoveryService;
    private final SystemConfigurationService configService;

    @Value("${app.cookie.secure:false}")
    private boolean isCookieSecure;

    @Value("${app.cookie.same-site:Lax}")
    private String cookieSameSite;

    @PostMapping("/initiate")
    public ResponseEntity<Map<String, String>> initiateAccountRecovery(@RequestBody Map<String, String> request) {
        accountRecoveryService.initiateRecovery(request.get("email"));

        return ResponseEntity.ok(Map.of(
                "message", "If an account exists, a recovery OTP has been sent to your email."
        ));
    }

    @PostMapping("/confirm")
    public ResponseEntity<LoginResponse> confirmAccountRecovery(@RequestBody Map<String, String> request) {

        AuthTokens tokens = accountRecoveryService.confirmRecovery(request.get("email"), request.get("otp"));

        ResponseCookie refreshCookie = generateSecureCookie("user_refresh_token", tokens.refreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(new LoginResponse(tokens.accessToken()));
    }

    @PostMapping("/admin/initiate")
    public ResponseEntity<Map<String, String>> initiateAdminAccountRecovery(@RequestBody Map<String, String> request) {
        adminAccountRecoveryService.initiateRecovery(request.get("adminEmail"));

        return ResponseEntity.ok(Map.of(
                "message", "If an account exists, a recovery OTP has been sent to your email."
        ));
    }

    @PostMapping("/admin/confirm")
    public ResponseEntity<LoginResponse> confirmAdminAccountRecovery(@RequestBody Map<String, String> request) {

        AuthTokens tokens = adminAccountRecoveryService.confirmRecovery(request.get("adminEmail"), request.get("otp"));

        ResponseCookie refreshCookie = generateSecureCookie("admin_refresh_token", tokens.refreshToken());

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .body(new LoginResponse(tokens.accessToken()));
    }

    private ResponseCookie generateSecureCookie(String cookieName, String refreshToken) {
        long durationDays = Long.parseLong(configService.getSetting("jwt_refresh_expiry_days", "7"));
        long maxAgeSeconds = durationDays * 24 * 60 * 60;

        return ResponseCookie.from(cookieName, refreshToken)
                .httpOnly(true)
                .secure(isCookieSecure)
                .sameSite(cookieSameSite)
                .path("/") // Set to root so the browser sends it correctly
                .maxAge(maxAgeSeconds)
                .build();
    }
}
