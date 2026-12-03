package com.tufu.movie.client.auth.service;

import com.tufu.movie.client.auth.dto.AuthResponse;
import com.tufu.movie.client.auth.dto.ClientLoginRequest;
import com.tufu.movie.client.auth.dto.RegisterRequest;
import com.tufu.movie.client.auth.dto.ResetPasswordRequest;
import com.tufu.movie.client.clientsocialaccount.dto.SocialTokenRequest;

/** Sign-up and sign-in for customer accounts (the clients table). */
public interface ClientAuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(ClientLoginRequest request);

    AuthResponse socialLogin(SocialTokenRequest request);

    AuthResponse refresh(String refreshToken);

    void logout(String refreshToken);

    void verifyEmail(String token);

    void resendVerification(Long clientId);

    void forgotPassword(String email);

    void resetPassword(ResetPasswordRequest request);
}
