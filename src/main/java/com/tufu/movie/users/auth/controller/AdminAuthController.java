package com.tufu.movie.users.auth.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tufu.movie.users.auth.dto.LoginRequest;
import com.tufu.movie.users.auth.dto.LoginResponse;
import com.tufu.movie.users.auth.dto.RefreshTokenRequest;
import com.tufu.movie.users.auth.service.AuthService;
import com.tufu.movie.security.Principals;
import com.tufu.movie.users.dto.UserResponse;
import com.tufu.movie.users.service.UserService;

import jakarta.validation.Valid;

/** Staff sign-in for the web admin. */
@RestController
@RequestMapping("/admin/auth")
public class AdminAuthController {

    private final AuthService authService;
    private final UserService userService;

    public AdminAuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshTokenRequest request) {
        authService.logout(request == null ? null : request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /** Returns the staff user the bearer token belongs to. */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(userService.findById(Principals.adminId(jwt)));
    }
}
