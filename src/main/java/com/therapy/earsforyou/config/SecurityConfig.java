package com.therapy.earsforyou.config;

import com.therapy.earsforyou.security.JwtFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtFilter jwtFilter;
    private final AuthenticationProvider authenticationProvider;

    @Value("${app.frontend.urls:http://localhost:3000,http://localhost:5173,http://localhost:5174}")
    private String frontendUrls;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception{
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/actuator/health").permitAll()
                        .requestMatchers("/api/v1/auth/user-login",
                                "/api/v1/auth/admin-login",
                                "/api/v1/auth/forgot-password",
                                "/api/v1/auth/forgot-admin-password",
                                "/api/v1/auth/reset-password",
                                "/api/v1/auth/reset-admin-password",
                                "/api/v1/auth/user-refresh",
                                "/api/v1/auth/admin-refresh",
                                "/api/v1/auth/recovery/initiate",
                                "/api/v1/auth/recovery/admin/initiate",
                                "/api/v1/auth/recovery/confirm",
                                "/api/v1/auth/recovery/admin/confirm",
                                "/api/v1/users/register-user",
                                "/api/v1/users/verify-user",
                                "/api/v1/users/resend-registration-otp",
                                "/api/v1/admins/register-admin",
                                "/api/v1/admins/verify-admin",
                                "/api/v1/admins/resend-registration-otp",
                                "/api/v1/auth/resend-forgotten-password-otp",
                                "/api/v1/auth/resend-admin-forgotten-password-otp").permitAll()
                        .requestMatchers("/api/v1/admins/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/users/**").hasRole("USER")
                        .anyRequest().authenticated())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 🚨 Split the comma-separated string to support BOTH the user and admin frontends
        List<String> allowedOrigins = Arrays.asList(frontendUrls.split(","));
        configuration.setAllowedOrigins(allowedOrigins);

        // Allow all structural HTTP methods including PATCH for settings
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));

        // Allow standard auth and content headers
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Origin"));

        // CRITICAL: Expose headers and allow credentials so your HttpOnly refresh token cookie can transit securely
        configuration.setExposedHeaders(List.of("Set-Cookie"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
