package com.metacycle.user.controller;

import com.metacycle.auth.dto.UserProfileResponse;
import com.metacycle.common.api.ApiResponse;
import com.metacycle.user.dto.CredentialSubmitRequest;
import com.metacycle.user.dto.UpdateProfileRequest;
import com.metacycle.user.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.metacycle.security.LoginPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UserProfileService profileService;

    public UserProfileController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @PutMapping("/me")
    public ApiResponse<UserProfileResponse> updateProfile(@AuthenticationPrincipal LoginPrincipal principal,
                                                           @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(profileService.updateProfile(principal.userId(), request));
    }

    @PutMapping("/me/identity-credential")
    public ApiResponse<UserProfileResponse> submitCredential(@AuthenticationPrincipal LoginPrincipal principal,
                                                              @Valid @RequestBody CredentialSubmitRequest request) {
        return ApiResponse.ok(profileService.submitCredential(principal.userId(), request.credentialUrl()));
    }
}
