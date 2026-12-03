package com.tufu.movie.users.auth.service;

import com.tufu.movie.users.auth.dto.LoginRequest;
import com.tufu.movie.users.auth.dto.LoginResponse;

/**
 * Sign-in for staff accounts (the users table). Client sign-in lives in
 * client.auth.
 */
public interface AuthService {

    LoginResponse login(LoginRequest request);

    LoginResponse refresh(String refreshToken);

    void logout(String refreshToken);
}
