package com.therapy.earsforyou.service.CLEANUP;

import com.therapy.earsforyou.repositories.AdminRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Service
public class AdminAccountCleanupService {
    private final AdminRepository adminRepository;
    private final Logger log = LoggerFactory.getLogger(AdminAccountCleanupService.class);

    // "Run at exactly 00:00 (Midnight) every single day"
    @Scheduled(cron = "0 0 0 * * ?")
    public void executeAdminAccountPurge() {
        log.info("Starting nightly purge of expired deleted accounts...");

        // Calculate the exact date 30 days ago from right now
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

        // Fire the Hard Delete query
        adminRepository.permanentlyDeleteExpiredAdminAccounts(thirtyDaysAgo);

        log.info("Nightly account purge complete.");
    }
}
