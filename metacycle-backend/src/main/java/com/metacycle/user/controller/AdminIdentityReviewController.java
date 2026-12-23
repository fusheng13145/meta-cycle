package com.metacycle.user.controller;

import com.metacycle.common.api.ApiResponse;
import com.metacycle.common.api.PageResponse;
import com.metacycle.security.LoginPrincipal;
import com.metacycle.user.dto.AdminIdentityReviewResponse;
import com.metacycle.user.dto.IdentityReviewRequest;
import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.service.UserProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin/identity-reviews")
@PreAuthorize("hasRole('ADMIN')")
public class AdminIdentityReviewController {

    private final UserProfileService profileService;

    public AdminIdentityReviewController(UserProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminIdentityReviewResponse>> list(
            @RequestParam(required = false, defaultValue = "PENDING") IdentityStatus status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return ApiResponse.ok(profileService.listReviews(status, page, size));
    }

    @PostMapping("/{userId}/approve")
    public ApiResponse<AdminIdentityReviewResponse> approve(@PathVariable Long userId,
                                                             @AuthenticationPrincipal LoginPrincipal principal,
                                                             @Valid @RequestBody IdentityReviewRequest request) {
        return ApiResponse.ok(profileService.review(userId, principal.userId(), true, request.note()));
    }

    @PostMapping("/{userId}/reject")
    public ApiResponse<AdminIdentityReviewResponse> reject(@PathVariable Long userId,
                                                            @AuthenticationPrincipal LoginPrincipal principal,
                                                            @Valid @RequestBody IdentityReviewRequest request) {
        return ApiResponse.ok(profileService.review(userId, principal.userId(), false, request.note()));
    }
}
