package com.metacycle.item.controller;

import com.metacycle.common.api.ApiResponse;
import com.metacycle.common.api.PageResponse;
import com.metacycle.item.dto.ItemSummaryResponse;
import com.metacycle.item.entity.ItemStatus;
import com.metacycle.item.service.ItemService;
import com.metacycle.security.LoginPrincipal;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1")
public class ItemInteractionController {

    private final ItemService itemService;

    public ItemInteractionController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping("/me/items")
    public ApiResponse<PageResponse<ItemSummaryResponse>> mine(
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @AuthenticationPrincipal LoginPrincipal principal) {
        return ApiResponse.ok(itemService.listMine(principal.userId(), status, page, size));
    }

    @GetMapping("/me/favorites")
    public ApiResponse<PageResponse<ItemSummaryResponse>> favorites(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @AuthenticationPrincipal LoginPrincipal principal) {
        return ApiResponse.ok(itemService.listFavorites(principal.userId(), page, size));
    }

    @PutMapping("/items/{itemId}/favorite")
    public ApiResponse<Void> favorite(@PathVariable Long itemId, @AuthenticationPrincipal LoginPrincipal principal) {
        itemService.favorite(principal.userId(), itemId);
        return ApiResponse.ok();
    }

    @DeleteMapping("/items/{itemId}/favorite")
    public ApiResponse<Void> unfavorite(@PathVariable Long itemId, @AuthenticationPrincipal LoginPrincipal principal) {
        itemService.unfavorite(principal.userId(), itemId);
        return ApiResponse.ok();
    }
}
