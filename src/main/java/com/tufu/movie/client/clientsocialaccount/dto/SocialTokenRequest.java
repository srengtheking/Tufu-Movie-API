package com.tufu.movie.client.clientsocialaccount.dto;

import com.tufu.movie.client.clientsocialaccount.enums.SocialProvider;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A provider credential obtained by the app: a Google or Apple ID token, or a Facebook
 * access token. {@code name} is optional; Apple only reveals the user's name to the app,
 * on first sign-in, so the app passes it along.
 */
public record SocialTokenRequest(
        @NotNull(message = "Provider is required") SocialProvider provider,
        @NotBlank(message = "Provider token is required") String token,
        @Size(max = 100) String name) {
}
