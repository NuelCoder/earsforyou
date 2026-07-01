package com.therapy.earsforyou.model.entities;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "mood_entries")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MoodEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Links this entry securely to a specific user
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"moodEntries", "journalEntries", "chatHistory", "crisisAlerts"})
    private User user;

    // E.g., "Anxious", "Calm", "Joyful", "Overwhelmed"
    @Column(nullable = false)
    private String primaryMood;

    // Sliders from the UI (1 to 10 scale)
    @Column(nullable = false)
    private Integer moodIntensity;

    @Column(nullable = false)
    private Integer stressLevel;

    @Column(nullable = false)
    private Integer energyLevel;

    // Automatically set when the user hits "Save"
    @Column(nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

}
