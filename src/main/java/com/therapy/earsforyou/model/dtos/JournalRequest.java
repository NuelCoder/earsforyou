package com.therapy.earsforyou.model.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class JournalRequest {
    private String title;

    @NotBlank(message = "Journal content cannot be empty")
    private String content;
}
