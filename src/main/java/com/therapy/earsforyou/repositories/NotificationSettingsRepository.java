package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.NotificationSettings;
import com.therapy.earsforyou.model.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationSettingsRepository extends JpaRepository<NotificationSettings, Long> {

    Optional<NotificationSettings> findByUser(User user);

    List<NotificationSettings> findByPushNotificationsTrue();
}