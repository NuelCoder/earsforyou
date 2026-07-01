package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.JournalEntry;
import com.therapy.earsforyou.model.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JournalEntryRepository extends JpaRepository<JournalEntry,Long> {

    Optional<JournalEntry> findByJournalId(Long journalId);

    List<JournalEntry> findAllByUserOrderByCreatedAtDesc(User user);

    JournalEntry findFirstByUserOrderByCreatedAtDesc(User user);

    @Override
    long count();
}
