package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.JournalEntry;
import com.therapy.earsforyou.model.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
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

    @Query(value = "SELECT DATE(created_at) as logDate, COUNT(journal_id) as journalCount " +
            "FROM journal_entries " + // <--- ADDED THE MISSING SPACE HERE!
            "WHERE created_at >= CURRENT_DATE - 7 " +
            "GROUP BY DATE(created_at) " +
            "ORDER BY logDate ASC",
            nativeQuery = true)
    List<Object[]> getJournalSubmissionsLast7Days();
}
