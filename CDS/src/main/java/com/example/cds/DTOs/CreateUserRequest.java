package com.example.cds.DTOs;

import jakarta.validation.constraints.*;

public record CreateUserRequest(

        @NotBlank
        @Size(min = 3, max = 30)
        String username,

        @NotBlank
        @Size(max = 50)
        String firstName,

        @Size(max = 50)
        String lastName,

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 2, max = 100)
        String password
) {}
