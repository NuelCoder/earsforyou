package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.enums.TargetSegment;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.model.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByUserOrderByCreatedAtDesc(User user);

    long countByTargetSegment(TargetSegment targetSegment);

    long countByUserAndIsReadFalse(User user);
}
