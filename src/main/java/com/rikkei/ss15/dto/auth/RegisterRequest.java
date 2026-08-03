package com.rikkei.ss15.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank
        @Pattern(regexp = "^(0|\\+84)[0-9]{9,10}$", message = "Phone number is invalid")
        String phone,

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 8, message = "Password must have at least 8 characters")
        String password
) {
}
