package com.metacycle.item.dto;

import java.time.LocalDateTime;

public record ReviewBriefResponse(String reviewerNickname, Integer score, String content, LocalDateTime createdAt) {
}
