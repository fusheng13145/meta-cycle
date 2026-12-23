package com.metacycle.item.dto;

import com.metacycle.item.entity.ConditionLevel;
import com.metacycle.item.entity.ItemStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ItemSummaryResponse(
        Long id,
        String title,
        Long categoryId,
        String categoryName,
        ConditionLevel conditionLevel,
        String campus,
        String coverImageUrl,
        Boolean saleEnabled,
        BigDecimal salePrice,
        Boolean rentEnabled,
        BigDecimal dailyRent,
        BigDecimal depositAmount,
        ItemStatus status,
        boolean occupied,
        Boolean favorited,
        Integer viewCount,
        List<String> tags,
        LocalDateTime createdAt
) {
}
