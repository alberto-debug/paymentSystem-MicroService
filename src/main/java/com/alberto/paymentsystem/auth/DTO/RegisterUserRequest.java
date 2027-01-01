package com.alberto.paymentsystem.auth.DTO;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record RegisterUserRequest(

        @NotBlank
        @Size(min = 3, max = 150)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 150)
        String email,

        @NotBlank
        @Size(min = 6, max = 20)
        @Pattern(regexp = "^[0-9.\\-/]+$",
                message = "O documento deve conter apenas números e pontuação (., -, /).")
        String documentNumber,

        @NotNull
        @Past
        LocalDate birthDate,

        @NotBlank
        @Size(min = 8, max = 100)
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).+$",
                message = "A senha deve conter ao menos uma letra maiúscula, uma minúscula, um número e um caractere especial.")
        String password

) {
}
