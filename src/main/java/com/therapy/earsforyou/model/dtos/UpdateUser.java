package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.EmploymentStatus;
import com.therapy.earsforyou.enums.Generation;
import com.therapy.earsforyou.enums.MaritalStatus;
import com.therapy.earsforyou.validation.ValidCountry;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UpdateUser {
    private String name;

    private String gender;

    @Email(message = "Please provide a valid email")
    private String email;

    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    private MaritalStatus maritalStatus;

    @Enumerated(EnumType.STRING)
    private Generation generation;

    @Enumerated(EnumType.STRING)
    private EmploymentStatus employmentStatus;

    @ValidCountry(message = "Please provide a valid, recognized country name.")
    private String country;
}
