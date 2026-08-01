package com.therapy.earsforyou.model.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequestDTO {

    @NotBlank(message = "Message cannot be empty")
    private String message;
}

