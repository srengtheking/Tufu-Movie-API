package com.tufu.movie.client.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Name is required") @Size(max = 100, message = "Name is too long") String username,
        @NotBlank(message = "Email is required") @Email(message = "Enter a valid email address") @Size(max = 320) String email,
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String password) {
}
