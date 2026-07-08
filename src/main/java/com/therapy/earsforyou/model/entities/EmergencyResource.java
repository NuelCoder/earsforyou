package com.therapy.earsforyou.model.entities;

import com.therapy.earsforyou.enums.ResourceType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "emergency_resources")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EmergencyResource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name; // e.g., "Nigerian Suicide Prevention Initiative"

    @Column(nullable = false)
    private String contactInfo; // e.g., "0806 210 6493" or a URL

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ResourceType resourceType; // "HOTLINE", "WEBSITE", "CLINIC"

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private String country; // e.g., "Nigeria" or "GLOBAL"

}
