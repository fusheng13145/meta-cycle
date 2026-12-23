package com.metacycle.item.controller;

import com.metacycle.common.api.ApiResponse;
import com.metacycle.item.dto.TagResponse;
import com.metacycle.item.service.ItemService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TagController {

    private final ItemService itemService;

    public TagController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping("/api/v1/tags")
    public ApiResponse<List<TagResponse>> listTags() {
        return ApiResponse.ok(itemService.listTags());
    }
}
