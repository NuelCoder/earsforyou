package com.therapy.earsforyou.service.LOGIN;

import com.therapy.earsforyou.model.dtos.AuthTokens;
import com.therapy.earsforyou.model.dtos.LoginRequest;
import com.therapy.earsforyou.security.JwtUtil;
import com.therapy.earsforyou.service.REFRESHTOKEN.RefreshTokenService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminLoginService {
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttemptService;
    private final SessionTrackerService sessionTrackerService;

    @Transactional
    public AuthTokens loginAdmin(LoginRequest request){
        String email = request.getUsername();

        loginAttemptService.checkLoginAllowed(email);

        sessionTrackerService.refreshSession(email);

        Authentication authentication;
        try {
            // Attempt standard authentication
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword())
            );
        } catch (Exception e) {
            // 3. FAILED: Register the failure and throw the error
            loginAttemptService.registerFailedLogin(email);
            throw new BadCredentialsException("Invalid email or password.");
        }

        loginAttemptService.registerSuccessfulLogin(email);

        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        String accessToken = jwtUtil.generateToken(userDetails);

        String refreshToken = refreshTokenService.createRefreshToken(userDetails.getUsername());

        return new AuthTokens(accessToken,refreshToken);
    }
}
