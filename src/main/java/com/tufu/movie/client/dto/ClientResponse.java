package com.tufu.movie.client.dto;

import java.time.Instant;

public record ClientResponse(
        Long id,
        String username,
        String email,
        String phone,
        String profileImage,
        boolean active,
        boolean emailVerified,
        boolean hasPassword,
        long coinBalance,
        Instant createdAt,
        Instant updatedAt) {
}
