package com.therapy.earsforyou.service.JOURNAL;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.JournalRequest;
import com.therapy.earsforyou.model.dtos.UpdateJournal;
import com.therapy.earsforyou.model.entities.JournalEntry;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.JournalEntryRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class JournalService {
    private final JournalEntryRepository journalEntryRepository;
    private final UserRepository userRepository;

    public JournalEntry createJournal(String email, JournalRequest request){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User Not Found"));

        JournalEntry newEntry = JournalEntry.builder()
                .user(user)
                .title(request.getTitle() != null ? request.getTitle() : "Untitled Entry")
                .content(request.getContent())
                .build();

        updateUserHeartbeat(user);

        return journalEntryRepository.save(newEntry);
    }

    public List<JournalEntry> retrieveUserJournals(String email){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User Not Found"));

        return journalEntryRepository.findAllByUserOrderByCreatedAtDesc(user);
    }

    public JournalEntry retrieveJournalById(String email, Long journalId){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User Not Found"));

        JournalEntry entry = journalEntryRepository.findByJournalId(journalId)
                .orElseThrow(() -> new BadRequestException("Journal Not Found"));

        if (!entry.getUser().getUserId().equals(user.getUserId())) {
            throw new BadRequestException("You do not have permission to view this entry");
        }

        return entry;
    }

    public JournalEntry updateJournal(String email, Long journalId, UpdateJournal journal) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User Not Found"));

        JournalEntry entry = journalEntryRepository.findByJournalId(journalId)
                .orElseThrow(() -> new BadRequestException("Journal Not Found"));

        if (!entry.getUser().getUserId().equals(user.getUserId())) {
            throw new BadRequestException("You do not have permission to modify this entry");
        }

        if (Objects.nonNull(journal.getTitle())) {
            entry.setTitle(journal.getTitle());
        }

        if (Objects.nonNull(journal.getContent())) {
            entry.setContent(journal.getContent());
        }

        updateUserHeartbeat(user);
        return journalEntryRepository.save(entry);
    }

    public void deleteJournal(String email, Long journalId){
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User Not Found"));

        JournalEntry entry = journalEntryRepository.findByJournalId(journalId)
                .orElseThrow(() -> new BadRequestException("Journal Not Found"));

        if (!entry.getUser().getUserId().equals(user.getUserId())) {
            throw new BadRequestException("You do not have permission to delete this entry");
        }

        journalEntryRepository.delete(entry);
    }

    private void updateUserHeartbeat(User user) {
        user.setLastActiveAt(LocalDateTime.now());
        userRepository.save(user);
    }
}
