package com.tufu.movie.client.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record ClientLoginRequest(
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Password is required") String password) {
}
