package com.therapy.earsforyou.controllers;

import com.therapy.earsforyou.model.dtos.JournalRequest;
import com.therapy.earsforyou.model.dtos.JournalResponse;
import com.therapy.earsforyou.model.dtos.UpdateJournal;
import com.therapy.earsforyou.model.entities.JournalEntry;
import com.therapy.earsforyou.service.JOURNAL.JournalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("api/v1/journal")
@RequiredArgsConstructor
public class JournalController {
    private final JournalService journalService;


    @PostMapping("/entry")
    public ResponseEntity<JournalResponse> createJournal(@Valid @RequestBody JournalRequest request){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        JournalEntry savedEntry = journalService.createJournal(currentEmail,request);

        return ResponseEntity.status(HttpStatus.CREATED).body(mapToResponse(savedEntry));
    }

    @GetMapping("/history")
    public ResponseEntity<List<JournalResponse>> retrieveAllJournals(){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        List<JournalEntry> history = journalService.retrieveUserJournals(currentEmail);

        List<JournalResponse> responseList = history.stream()
                .map(this::mapToResponse)
                .toList();

        return ResponseEntity.ok(responseList);
    }

    @GetMapping("/retrieve/{id}")
    public ResponseEntity<JournalResponse> retrieveJournalById(@PathVariable Long journalId){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        JournalEntry entry = journalService.retrieveJournalById(currentEmail, journalId);

        return ResponseEntity.ok(mapToResponse(entry));
    }

    @PutMapping("/update-journal/{id}")
    public ResponseEntity<JournalResponse> updateJournal(@PathVariable Long journalId, @Valid @RequestBody UpdateJournal journal){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        JournalEntry updatedJournal = journalService.updateJournal(currentEmail,journalId, journal);

        return ResponseEntity.ok(mapToResponse(updatedJournal));

    }

    @DeleteMapping("/delete-journal/{id}")
    public ResponseEntity<Void> deleteJournal(@PathVariable Long journalId){
        String currentEmail = SecurityContextHolder.getContext().getAuthentication().getName();

        journalService.deleteJournal(currentEmail,journalId);

        return ResponseEntity.noContent().build();

    }

    private JournalResponse mapToResponse(JournalEntry entry) {
        return JournalResponse.builder()
                .journalId(entry.getJournalId())
                .title(entry.getTitle())
                .content(entry.getContent())
                .createdAt(entry.getCreatedAt())
                .updatedAt(entry.getUpdatedAt())
                .build();
    }
}
