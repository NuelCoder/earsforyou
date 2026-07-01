package com.therapy.earsforyou.model.dtos;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.therapy.earsforyou.enums.EmploymentStatus;
import com.therapy.earsforyou.enums.Generation;
import com.therapy.earsforyou.enums.MaritalStatus;
import com.therapy.earsforyou.validation.ValidCountry;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PendingUserDTO {

    @NotBlank(message = "Please provide your name")
    private String name;

    @NotBlank(message = "Please provide your gender")
    private String gender;

    @NotBlank(message = "Please provide an email")
    @Email(message = "Please provide a valid email")
    private String email;

    @Pattern(
            regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*()_+=\\-{}\\[\\]:;\"'<>,.?/]).{8,}$",
            message = "Password must be at least 8 characters long and contain uppercase, lowercase, digit, and special character"
    )
    @NotBlank(message = "Please provide a password")
    private String password;

    @NotNull(message = "Please provide your date of birth")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfBirth;

    @NotNull(message = "Please provide your marital status")
    private MaritalStatus maritalStatus;

    @NotNull(message = "Please provide your employment status")
    private EmploymentStatus employmentStatus;

    @NotBlank(message = "Please provide a country")
    @ValidCountry(message = "Please provide a valid, recognized country name.")
    private String country;

}
