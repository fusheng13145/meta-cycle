package com.metacycle.common.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

public record PageResponse<T>(List<T> records, long total, int page, int size) {

    public static <R> PageResponse<R> of(Page<?> source, List<R> records) {
        return new PageResponse<>(records, source.getTotal(), (int) source.getCurrent(), (int) source.getSize());
    }
}
