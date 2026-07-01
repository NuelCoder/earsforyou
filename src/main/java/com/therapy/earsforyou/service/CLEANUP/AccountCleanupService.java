package com.therapy.earsforyou.service.CLEANUP;

import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AccountCleanupService {
    private final UserRepository userRepository;
    private final Logger log = LoggerFactory.getLogger(AccountCleanupService.class);

    // "Run at exactly 00:00 (Midnight) every single day"
    @Scheduled(cron = "0 0 0 * * ?")
    public void executeAccountPurge() {
        log.info("Starting nightly purge of expired deleted accounts...");

        // Calculate the exact date 30 days ago from right now
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

        // Fire the Hard Delete query
        userRepository.permanentlyDeleteExpiredAccounts(thirtyDaysAgo);

        log.info("Nightly account purge complete.");
    }
}
