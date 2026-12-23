package com.metacycle.item.controller;

import com.metacycle.common.api.ApiResponse;
import com.metacycle.common.api.PageResponse;
import com.metacycle.item.dto.ItemDetailResponse;
import com.metacycle.item.dto.ItemSearchQuery;
import com.metacycle.item.dto.ItemSummaryResponse;
import com.metacycle.item.dto.ItemUpsertRequest;
import com.metacycle.item.entity.ConditionLevel;
import com.metacycle.item.entity.ItemFlowMode;
import com.metacycle.item.entity.ItemSort;
import com.metacycle.item.service.ItemService;
import com.metacycle.security.LoginPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@Validated
@RestController
@RequestMapping("/api/v1/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ItemSummaryResponse>> search(
            @RequestParam(required = false) @Size(max = 100, message = "关键词不能超过 100 个字符") String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) @DecimalMin(value = "0", message = "最低价不能为负数")
            @DecimalMax(value = "99999999.99", message = "最低价超出范围") BigDecimal minPrice,
            @RequestParam(required = false) @DecimalMin(value = "0", message = "最高价不能为负数")
            @DecimalMax(value = "99999999.99", message = "最高价超出范围") BigDecimal maxPrice,
            @RequestParam(required = false) ConditionLevel condition,
            @RequestParam(required = false) String campus,
            @RequestParam(defaultValue = "ALL") ItemFlowMode mode,
            @RequestParam(defaultValue = "LATEST") ItemSort sort,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size,
            @AuthenticationPrincipal LoginPrincipal principal) {
        Long viewerId = principal == null ? null : principal.userId();
        ItemSearchQuery query = new ItemSearchQuery(
                keyword, categoryId, minPrice, maxPrice, condition, campus, mode, sort, page, size);
        return ApiResponse.ok(itemService.search(query, viewerId));
    }

    @GetMapping("/{itemId}")
    public ApiResponse<ItemDetailResponse> detail(@PathVariable Long itemId,
                                                   @AuthenticationPrincipal LoginPrincipal principal) {
        return ApiResponse.ok(itemService.getDetail(principal == null ? null : principal.userId(), itemId));
    }

    @PostMapping
    public ApiResponse<ItemDetailResponse> create(@AuthenticationPrincipal LoginPrincipal principal,
                                                   @Valid @RequestBody ItemUpsertRequest request) {
        return ApiResponse.ok(itemService.create(principal.userId(), request));
    }

    @PutMapping("/{itemId}")
    public ApiResponse<ItemDetailResponse> update(@PathVariable Long itemId,
                                                   @AuthenticationPrincipal LoginPrincipal principal,
                                                   @Valid @RequestBody ItemUpsertRequest request) {
        return ApiResponse.ok(itemService.update(principal.userId(), itemId, request));
    }

    @PostMapping("/{itemId}/off-shelf")
    public ApiResponse<ItemDetailResponse> offShelf(@PathVariable Long itemId,
                                                     @AuthenticationPrincipal LoginPrincipal principal) {
        return ApiResponse.ok(itemService.offShelf(principal.userId(), itemId));
    }

    @PostMapping("/{itemId}/relist")
    public ApiResponse<ItemDetailResponse> relist(@PathVariable Long itemId,
                                                   @AuthenticationPrincipal LoginPrincipal principal) {
        return ApiResponse.ok(itemService.relist(principal.userId(), itemId));
    }
}
