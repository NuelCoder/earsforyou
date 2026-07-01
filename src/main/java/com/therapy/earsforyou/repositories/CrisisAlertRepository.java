package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.CrisisAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrisisAlertRepository extends JpaRepository<CrisisAlert,Long> {

    Optional<CrisisAlert> findByAlertId(Long alertId);

    // Finds all 'Active' alerts that an Admin hasn't handled yet
    List<CrisisAlert> findByResolvedFalseOrderByDetectedAtDesc();

    // Total count of unresolved alerts (Great for a dashboard 'badge' notification)
    long countByResolvedFalse();
}
