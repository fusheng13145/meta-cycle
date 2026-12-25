package com.metacycle.auth.controller;

import com.metacycle.auth.dto.AuthResponse;
import com.metacycle.auth.dto.LoginRequest;
import com.metacycle.auth.dto.RegisterRequest;
import com.metacycle.auth.dto.UserProfileResponse;
import com.metacycle.auth.service.AuthService;
import com.metacycle.common.api.ApiResponse;
import com.metacycle.security.LoginPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<UserProfileResponse> me(@AuthenticationPrincipal LoginPrincipal principal) {
        return ApiResponse.ok(authService.currentProfile(principal.userId()));
    }
}
