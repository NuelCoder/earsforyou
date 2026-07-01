package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.PendingUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PendingUserRepository extends JpaRepository<PendingUser,Long> {

    Optional<PendingUser> findByPendingUserId(Long pendingUserId);

    Optional<PendingUser> findByEmail(String email);

    List<PendingUser> findByCreatedAt (LocalDateTime createdAt);

    boolean existsByEmail(String email);
}
