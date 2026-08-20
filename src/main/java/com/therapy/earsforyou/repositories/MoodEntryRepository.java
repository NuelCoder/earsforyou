package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.MoodEntry;
import com.therapy.earsforyou.model.entities.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface MoodEntryRepository extends JpaRepository<MoodEntry,Long> {

    List<MoodEntry> findAllByUserOrderByCreatedAtDesc(User user);

    // 2. Fetch data for a specific timeframe (For the "Weekly Mood Analytics" charts)
    @Query("SELECT m FROM MoodEntry m WHERE m.user = :user AND m.createdAt >= :startDate ORDER BY m.createdAt ASC")
    List<MoodEntry> findUserAnalyticsForTimeframe(User user, LocalDateTime startDate);

    // 3. Find the most recent check-in (Useful for the "Home Dashboard Greeting")
    MoodEntry findFirstByUserOrderByCreatedAtDesc(User user);

    @Query("SELECT m.primaryMood, COUNT(m.id) " +
            "FROM MoodEntry m " +
            "GROUP BY m.primaryMood")
    List<Object[]> getMoodDistribution();

    @Query("SELECT COUNT(m) FROM MoodEntry m")
    long getTotalMoodCount();
}
