package com.therapy.earsforyou.model.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "system_audit_logs")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SystemAuditLogs {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String adminEmail; // Who did it

    @Column(nullable = false)
    private String action; // e.g., "SUSPENDED_USER", "ADDED_RESOURCE", "GENERATED_OTP"

    @Column(nullable = false, columnDefinition = "TEXT")
    private String target; // e.g., "User ID: 45", "Resource: Samaritans"

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime timestamp;
}
