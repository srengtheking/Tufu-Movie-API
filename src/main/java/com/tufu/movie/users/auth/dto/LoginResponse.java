package com.tufu.movie.users.auth.dto;

import com.tufu.movie.users.dto.UserResponse;

public record LoginResponse(
                String accessToken,
                String refreshToken,
                String tokenType,
                long expiresIn,
                UserResponse user) {
}
