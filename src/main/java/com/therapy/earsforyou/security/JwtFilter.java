package com.therapy.earsforyou.security;

import com.therapy.earsforyou.service.LOGIN.SessionTrackerService;
import com.therapy.earsforyou.service.LOGOUT.LogoutService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Date;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;
    private final LogoutService logoutService;
    private final RedisSecurityCache redisSecurityCache;
    private final SessionTrackerService sessionTrackerService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        // 1. Check for the Bearer token (Let missing tokens pass to trigger the 401 Entry Point)
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7);
        String username;
        Date issuedAt;

        // 2. Catch Malformed or Expired Tokens immediately -> 401
        try {
            username = jwtUtil.extractUserName(jwt);
            issuedAt = jwtUtil.extractIssuedAt(jwt);
        } catch (Exception e) {
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token. Please log in again.");
            return;
        }

        // 3. The Redis Strike: Block blacklisted tokens instantly -> 401
        if (logoutService.isTokenBlacklisted(jwt)) {
            sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Token is blacklisted. Please log in again.");
            return;
        }

        // 4. The Redis Kill-Switch: Block suspended users -> 403
        if (username != null && redisSecurityCache.isUserSuspended(username)) {
            sendErrorResponse(response, HttpServletResponse.SC_FORBIDDEN, "Account has been suspended by an Administrator. Access revoked.");
            return;
        }

        if (username != null) {
            Long cutoffTime = redisSecurityCache.getTokenCutoffTime(username);
            if (cutoffTime != null && issuedAt.getTime() < cutoffTime) {
                // The token was issued BEFORE the admin suspended the account.
                sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Session expired due to account security changes. Please log in again.");
                return;
            }
        }


        // 5. Normal Authentication flow
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);

            if (!userDetails.isAccountNonLocked() || !userDetails.isEnabled()) {
                sendErrorResponse(response, HttpServletResponse.SC_FORBIDDEN, "Account has been suspended by an Administrator. Access revoked.");
                return;
            }

            if (jwtUtil.isTokenValid(jwt, userDetails)) {
                boolean isUser = userDetails.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_USER"));
                if (isUser) {
                    if (!sessionTrackerService.isSessionAlive(username)) {
                        sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Session expired due to inactivity. Please log in again.");
                        return;
                    }
                }
                sessionTrackerService.refreshSession(username);

                UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            } else {
                sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED, "Token is invalid.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    // Helper method to keep your code clean
    private void sendErrorResponse(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\": \"" + message + "\"}");
    }
}