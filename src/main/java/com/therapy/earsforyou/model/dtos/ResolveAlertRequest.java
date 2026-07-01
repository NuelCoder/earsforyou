package com.therapy.earsforyou.model.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ResolveAlertRequest {
    @NotBlank(message = "Please provide a note for easy audit understanding ")
    private String adminNotes;
}
