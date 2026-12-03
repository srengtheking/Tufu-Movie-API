package com.tufu.movie.users.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * @param username the account's username or email address
 */
public record LoginRequest(
                @NotBlank(message = "Username or email is required") String username,
                @NotBlank(message = "Password is required") String password) {
}
