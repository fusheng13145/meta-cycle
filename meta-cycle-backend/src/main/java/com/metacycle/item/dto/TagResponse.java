package com.metacycle.item.dto;

import com.metacycle.item.entity.ItemTag;

public record TagResponse(Long id, String name) {

    public static TagResponse from(ItemTag tag) {
        return new TagResponse(tag.getId(), tag.getName());
    }
}
