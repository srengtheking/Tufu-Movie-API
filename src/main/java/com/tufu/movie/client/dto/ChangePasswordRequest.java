package com.tufu.movie.client.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** {@code currentPassword} may be omitted only by social-only accounts setting a first password. */
public record ChangePasswordRequest(
        String currentPassword,
        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 128, message = "Password must be at least 8 characters") String newPassword) {
}
