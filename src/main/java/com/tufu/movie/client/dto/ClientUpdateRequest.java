package com.tufu.movie.client.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Profile changes. Null fields are left unchanged. Changing the email marks it unverified
 * and sends a new verification email.
 */
public record ClientUpdateRequest(
        @Size(min = 1, max = 100, message = "Name must be 1 to 100 characters") String username,
        @Email(message = "Enter a valid email address") @Size(max = 320) String email,
        @Pattern(regexp = "^$|^\\+?[0-9 ()-]{6,20}$", message = "Enter a valid phone number") String phone,
        @Size(max = 1024) String profileImage) {
}
