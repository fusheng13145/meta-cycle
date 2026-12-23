package com.metacycle.catalog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.metacycle.catalog.entity.ItemCategory;
import com.metacycle.catalog.mapper.ItemCategoryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogService {

    private final ItemCategoryMapper categoryMapper;

    public CatalogService(ItemCategoryMapper categoryMapper) {
        this.categoryMapper = categoryMapper;
    }

    @Transactional(readOnly = true)
    public List<ItemCategory> listEnabledCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<ItemCategory>()
                .eq(ItemCategory::getEnabled, true)
                .orderByAsc(ItemCategory::getSortOrder, ItemCategory::getId));
    }
}
