package com.metacycle.catalog.controller;

import com.metacycle.catalog.entity.ItemCategory;
import com.metacycle.catalog.service.CatalogService;
import com.metacycle.common.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ApiResponse<List<ItemCategory>> listCategories() {
        return ApiResponse.ok(catalogService.listEnabledCategories());
    }
}
