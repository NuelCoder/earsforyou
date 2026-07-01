package com.therapy.earsforyou.model.entities;

import com.therapy.earsforyou.enums.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "pending_admin")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PendingAdmin {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long pendingAdminId;

    @Column(nullable = false)
    @NotBlank(message = "Please provide your name")
    private String adminName;

    @Column(unique = true, nullable = false)
    @NotBlank(message = "Please provide your email")
    @Email(message = "Please provide a valid email")
    private String adminEmail;

    @Pattern(
            regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*()_+=\\-{}\\[\\]:;\"'<>,.?/]).{8,}$",
            message = "Password must be at least 8 characters long and contain uppercase, lowercase, digit, and special character"
    )
    @Column(nullable = false)
    @NotBlank(message = "Please provide ypur passwod")
    private String adminPassword;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    private String otp;

}
