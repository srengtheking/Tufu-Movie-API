package com.tufu.movie.client.auth.dto;

import com.tufu.movie.client.dto.ClientResponse;

/** @param newAccount true when this call created the account (social sign-up) */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        ClientResponse client,
        boolean newAccount) {
}
