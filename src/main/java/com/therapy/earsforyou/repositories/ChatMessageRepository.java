package com.therapy.earsforyou.repositories;

import java.util.Optional;
import java.util.List;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.therapy.earsforyou.model.entities.ChatMessage;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long>{
    
    Optional<ChatMessage>findByChatId(Long chatId);

    // Get all messages for a specific user, ordered by time
    List<ChatMessage> findByUserOrderByTimestampAsc(User user);

    // Helps system to be scalable
    Page<ChatMessage> findByUser(User user,Pageable pageable);

    // Get only the most recent messages (e.g., for a quick history load)
    List<ChatMessage> findTop50ByUserOrderByTimestampDesc(User user);

    long countByRole(Role role);

    long countByUserAndRole(User user, Role role);

    List<ChatMessage> findTop10ByUserOrderByTimestampDesc(User user);


}
