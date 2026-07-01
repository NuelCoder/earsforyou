package com.therapy.earsforyou.service.DASHBOARD;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.dtos.DashboardMetricsDTO;
import com.therapy.earsforyou.repositories.ChatMessageRepository;
import com.therapy.earsforyou.repositories.JournalEntryRepository;
import com.therapy.earsforyou.repositories.MoodEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {
    private final UserRepository userRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final MoodEntryRepository moodEntryRepository;
    private final JournalEntryRepository  journalEntryRepository;


    @Cacheable(value = "admin_platform_metrics")
    public DashboardMetricsDTO getPlatformMetrics(){
        return DashboardMetricsDTO.builder()
                .totalUsers(userRepository.count())
                .activeUsers(userRepository.countBySuspendedFalseAndRole(Role.USER))
                .journalEntries(journalEntryRepository.count())
                .moodLogs(moodEntryRepository.count())
                .aiChats(chatMessageRepository.countByRole(Role.USER))
                .build();
    }

    public byte[] exportDashboardToCsv(){
        DashboardMetricsDTO dashboardMetricsDTO = getPlatformMetrics();

        // Using a StringBuilder to manually construct the CSV string
        StringBuilder csvBuilder = new StringBuilder();

        // Define CSV Headers
        csvBuilder.append("Metric,Value\n");

        //Append Data Rows
        csvBuilder.append("Total Users,").append(dashboardMetricsDTO.getTotalUsers()).append("\n");
        csvBuilder.append("Active Users,").append(dashboardMetricsDTO.getActiveUsers()).append("\n");
        csvBuilder.append("Journal Entries,").append(dashboardMetricsDTO.getJournalEntries()).append("\n");
        csvBuilder.append("Mood Logs,").append(dashboardMetricsDTO.getMoodLogs()).append("\n");
        csvBuilder.append("AI Chats,").append(dashboardMetricsDTO.getAiChats()).append("\n");

        // Convert the final string to a byte array for HTTP transmission
        return csvBuilder.toString().getBytes();
    }
}
