package com.therapy.earsforyou.service.LOGIN;

import com.therapy.earsforyou.exceptions.AccountPendingRecoveryException;
import com.therapy.earsforyou.exceptions.AccountPermanentlyDeletedException;
import com.therapy.earsforyou.model.dtos.AuthTokens;
import com.therapy.earsforyou.model.dtos.LoginRequest;
import com.therapy.earsforyou.model.dtos.LoginResponse;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.UserRepository;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserLoginService {
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final UserRepository userRepository;
    private final LoginAttemptService loginAttemptService;
    private final SessionTrackerService sessionTrackerService;

    @Transactional
    public AuthTokens loginUser(LoginRequest request){
        String email = request.getUsername();

        loginAttemptService.checkLoginAllowed(email);

        sessionTrackerService.refreshSession(email);

        User user = userRepository.findAnyByEmailIncludingDeleted(request.getUsername())
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        recoverUserAccount(user);

        Authentication authentication;
        try {
            // Attempt standard authentication
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword())
            );
        } catch (Exception e) {
            // 3. FAILED: Register the failure and throw a BadCredentialsException
            loginAttemptService.registerFailedLogin(email);
            throw new BadCredentialsException("Invalid email or password.");
        }

        loginAttemptService.registerSuccessfulLogin(email);

        UserDetails userDetails =(UserDetails)authentication.getPrincipal();

        String accessToken = jwtUtil.generateToken(userDetails);

        String refreshToken = refreshTokenService.createRefreshToken(userDetails.getUsername());

        return new AuthTokens(accessToken, refreshToken);
    }

    private void recoverUserAccount(User user){
        if (user.isSuspended()){
            throw new DisabledException("Your account has been suspended by an Administrator. Please contact support.");
        }
        if (user.isDeleted()) {
            LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

            if (user.getUpdatedAt().isBefore(thirtyDaysAgo)) {
                // The account was deleted MORE than 30 days ago.
                // (The Grim Reaper job will clean this up, but we block them just in case).
                throw new AccountPermanentlyDeletedException("This account has been permanently deleted and cannot be recovered.");
            } else {
                // They are inside the 30-day window!
                // Throw this specific exception so the frontend knows to show the "Recover Account" popup.
                throw new AccountPendingRecoveryException("Account is marked for deletion. Would you like to recover it?");
            }
        }
    }
}
