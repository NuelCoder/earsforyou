package com.therapy.earsforyou.model.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;

@Entity
@Table(name = "notification_settings")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Links these settings directly to a specific user
    @OneToOne
    @JoinColumn(name = "user_id", referencedColumnName = "userId")
    private User user;

    @Column(nullable = false)
    private boolean pushNotifications;

    @Column(nullable = false)
    private boolean emailNotifications;

    @Column(nullable = false)
    private boolean moodReminders;

    @Column
    private LocalTime moodReminderTime;

    @Column(nullable = false)
    private boolean journalReminders;

    @Column(nullable = false)
    private boolean therapySessionReminders;

    @Column(nullable = false)
    private boolean communityActivity;
}