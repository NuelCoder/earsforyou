package com.therapy.earsforyou.model.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class EmailChangeRequest {
    private String oldEmail;
    private String newEmail;
}
