package com.metacycle.item.dto;

import java.math.BigDecimal;

public record ItemSearchQuery(
        String keyword,
        Long categoryId,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        com.metacycle.item.entity.ConditionLevel conditionLevel,
        String campus,
        com.metacycle.item.entity.ItemFlowMode mode,
        com.metacycle.item.entity.ItemSort sort,
        int page,
        int size
) {
}
