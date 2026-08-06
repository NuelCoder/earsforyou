package com.therapy.earsforyou.config;

import com.therapy.earsforyou.enums.EmploymentStatus;
import com.therapy.earsforyou.enums.Generation;
import com.therapy.earsforyou.enums.MaritalStatus;
import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.entities.Admin;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.AdminRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class TestAccountSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {

        // 1. Create a Test User (For the Main App)
        String userEmail = "test@earsforyou.com";
        if (userRepository.findByEmail(userEmail).isEmpty()) {
            User testUser = User.builder()
                    .name("Frontend Tester")
                    .email(userEmail)
                    .password(passwordEncoder.encode("Password123!"))
                    .role(Role.USER)
                    .country("Nigeria")
                    .gender("NON-BINARY")
                    .maritalStatus(MaritalStatus.SINGLE)
                    .employmentStatus(EmploymentStatus.EMPLOYED)
                    .generation(Generation.GEN_Z)
                    .dateOfBirth(LocalDate.parse("2000-01-01"))
                    .suspended(false)
                    .deleted(false)
                    .createdAt(LocalDateTime.now())
                    .lastActiveAt(LocalDateTime.now())
                    .build();

            userRepository.save(testUser);
            System.out.println("✅ Seeded Test User -> " + userEmail + " / Password123!");
        }

        // 2. Create a Test Admin (For the Admin Dashboard)
        String adminEmail = "admin@earsforyou.com";
        if (adminRepository.findAdminByAdminEmail(adminEmail).isEmpty()) {
            Admin testAdmin = Admin.builder()
                    .adminName("Super Admin")
                    .adminEmail(adminEmail)
                    .adminPassword(passwordEncoder.encode("Admin123!"))
                    .role(Role.ADMIN)
                    .build();

            adminRepository.save(testAdmin);
            System.out.println("✅ Seeded Test Admin -> " + adminEmail + " / Admin123!");
        }
    }
}