package com.tufu.movie.security.token;

public record TokenPair(String accessToken, String refreshToken, long expiresIn) {
}
