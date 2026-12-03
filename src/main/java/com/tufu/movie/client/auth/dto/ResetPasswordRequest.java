package com.tufu.movie.client.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "Token is required") String token,
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String newPassword) {
}
