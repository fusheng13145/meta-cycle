package com.metacycle.item.dto;

import java.util.List;

public record ItemDetailResponse(
        ItemSummaryResponse summary,
        String description,
        String pickupLocation,
        List<String> imageUrls,
        SellerBriefResponse owner,
        List<ReviewBriefResponse> recentReviews,
        boolean canEdit
) {
}
