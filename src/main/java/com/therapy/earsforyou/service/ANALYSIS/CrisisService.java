package com.therapy.earsforyou.service.ANALYSIS;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.entities.CrisisAlert;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.CrisisAlertRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CrisisService {
    private final CrisisAlertRepository crisisAlertRepository;
    private final UserRepository userRepository;

    /**
     * Called by the Kafka Consumer when a danger word is hit
     */
    @Transactional
    public void recordCrisis(String email, String content) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (Objects.nonNull(user)) {
            CrisisAlert alert = CrisisAlert.builder()
                    .user(user)
                    .flaggedContent(content)
                    .build();
            crisisAlertRepository.save(alert);
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<CrisisAlert> getActiveAlerts(){
        return crisisAlertRepository.findByResolvedFalseOrderByDetectedAtDesc();
    }

    @PreAuthorize("hasRole('ADMIN)")
    public void resolveAlert(Long alertId, String notes){
        CrisisAlert alert = crisisAlertRepository.findByAlertId(alertId)
                .orElseThrow(() -> new BadRequestException("Alert Not Found"));
        alert.setResolved(true);
        alert.setAdminNotes(notes);
        crisisAlertRepository.save(alert);
    }
}
