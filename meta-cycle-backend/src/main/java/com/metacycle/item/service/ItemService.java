package com.metacycle.item.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.metacycle.catalog.entity.ItemCategory;
import com.metacycle.catalog.mapper.ItemCategoryMapper;
import com.metacycle.common.api.PageResponse;
import com.metacycle.common.exception.BizException;
import com.metacycle.common.exception.ErrorCode;
import com.metacycle.item.dto.ItemDetailResponse;
import com.metacycle.item.dto.ItemSearchQuery;
import com.metacycle.item.dto.ItemSummaryResponse;
import com.metacycle.item.dto.ItemUpsertRequest;
import com.metacycle.item.dto.ReviewBriefResponse;
import com.metacycle.item.dto.SellerBriefResponse;
import com.metacycle.item.dto.TagResponse;
import com.metacycle.item.entity.BizFavorite;
import com.metacycle.item.entity.BizItem;
import com.metacycle.item.entity.BizItemImage;
import com.metacycle.item.entity.BizItemOccupancy;
import com.metacycle.item.entity.ConditionLevel;
import com.metacycle.item.entity.ItemFlowMode;
import com.metacycle.item.entity.ItemSort;
import com.metacycle.item.entity.ItemStatus;
import com.metacycle.item.entity.ItemTag;
import com.metacycle.item.mapper.BizFavoriteMapper;
import com.metacycle.item.mapper.BizItemImageMapper;
import com.metacycle.item.mapper.BizItemMapper;
import com.metacycle.item.mapper.BizItemOccupancyMapper;
import com.metacycle.item.mapper.ItemTagMapper;
import com.metacycle.user.entity.IdentityStatus;
import com.metacycle.user.entity.SysUser;
import com.metacycle.user.entity.UserRole;
import com.metacycle.user.mapper.SysUserMapper;
import com.metacycle.user.service.UserAccessService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ItemService {

    private final BizItemMapper itemMapper;
    private final ItemCategoryMapper categoryMapper;
    private final BizItemImageMapper imageMapper;
    private final ItemTagMapper tagMapper;
    private final BizFavoriteMapper favoriteMapper;
    private final BizItemOccupancyMapper occupancyMapper;
    private final SysUserMapper userMapper;
    private final UserAccessService accessService;
    private final JdbcTemplate jdbcTemplate;

    public ItemService(BizItemMapper itemMapper,
                       ItemCategoryMapper categoryMapper,
                       BizItemImageMapper imageMapper,
                       ItemTagMapper tagMapper,
                       BizFavoriteMapper favoriteMapper,
                       BizItemOccupancyMapper occupancyMapper,
                       SysUserMapper userMapper,
                       UserAccessService accessService,
                       JdbcTemplate jdbcTemplate) {
        this.itemMapper = itemMapper;
        this.categoryMapper = categoryMapper;
        this.imageMapper = imageMapper;
        this.tagMapper = tagMapper;
        this.favoriteMapper = favoriteMapper;
        this.occupancyMapper = occupancyMapper;
        this.userMapper = userMapper;
        this.accessService = accessService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public ItemDetailResponse create(Long userId, ItemUpsertRequest request) {
        SysUser owner = accessService.requireVerifiedActive(userId);
        PreparedItem prepared = validateRequest(request, owner);
        LocalDateTime now = LocalDateTime.now();
        BizItem item = new BizItem();
        applyPrepared(item, prepared);
        item.setOwnerId(userId);
        item.setStatus(ItemStatus.ON_SHELF);
        item.setVersion(0);
        item.setViewCount(0);
        item.setCreatedAt(now);
        item.setUpdatedAt(now);
        itemMapper.insert(item);
        replaceRelations(item.getId(), prepared.tags(), prepared.images());
        return getDetail(userId, item.getId());
    }

    @Transactional
    public ItemDetailResponse update(Long userId, Long itemId, ItemUpsertRequest request) {
        SysUser user = accessService.requireVerifiedActive(userId);
        BizItem item = requireOwnedItemForUpdate(userId, itemId);
        if (item.getStatus() == ItemStatus.SOLD || item.getStatus() == ItemStatus.ARCHIVED) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "已售出或已归档的物品不能继续编辑");
        }
        if (isOccupied(itemId)) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "物品存在进行中的订单占用，暂不可修改");
        }
        PreparedItem prepared = validateRequest(request, user);
        int updated = updateItemContent(item, prepared);
        if (updated == 0) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT);
        }
        replaceRelations(itemId, prepared.tags(), prepared.images());
        return getDetail(userId, itemId);
    }

    @Transactional
    public ItemDetailResponse offShelf(Long userId, Long itemId) {
        accessService.requireActiveUser(userId);
        BizItem item = requireOwnedItemForUpdate(userId, itemId);
        if (item.getStatus() == ItemStatus.OFF_SHELF) {
            return getDetail(userId, itemId);
        }
        if (item.getStatus() != ItemStatus.ON_SHELF) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "仅上架中的物品可以下架");
        }
        if (isOccupied(itemId)) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "物品已被订单占用，不能直接下架");
        }
        updateStatus(item, ItemStatus.OFF_SHELF);
        return getDetail(userId, itemId);
    }

    @Transactional
    public ItemDetailResponse relist(Long userId, Long itemId) {
        accessService.requireVerifiedActive(userId);
        BizItem item = requireOwnedItemForUpdate(userId, itemId);
        if (item.getStatus() == ItemStatus.ON_SHELF) {
            return getDetail(userId, itemId);
        }
        if (item.getStatus() != ItemStatus.OFF_SHELF && item.getStatus() != ItemStatus.DRAFT) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "当前物品状态不支持重新上架");
        }
        if (isOccupied(itemId)) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT, "物品已被其他有效订单占用，不能上架");
        }
        updateStatus(item, ItemStatus.ON_SHELF);
        return getDetail(userId, itemId);
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemSummaryResponse> search(ItemSearchQuery filter, Long viewerId) {
        BigDecimal minPrice = nonNegativeOrNull(filter.minPrice());
        BigDecimal maxPrice = nonNegativeOrNull(filter.maxPrice());
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "最低价格不能高于最高价格");
        }

        QueryWrapper<BizItem> query = new QueryWrapper<>();
        query.eq("status", ItemStatus.ON_SHELF);
        query.notExists("SELECT 1 FROM biz_item_occupancy occ WHERE occ.item_id = biz_item.id");
        if (hasText(filter.keyword())) {
            String keyword = filter.keyword().trim();
            query.and(wrapper -> wrapper.like("title", keyword)
                    .or().like("description", keyword));
        }
        if (filter.categoryId() != null) {
            query.eq("category_id", filter.categoryId());
        }
        if (filter.conditionLevel() != null) {
            query.eq("condition_level", filter.conditionLevel());
        }
        if (hasText(filter.campus())) {
            query.eq("campus", filter.campus().trim());
        }
        ItemFlowMode mode = filter.mode() == null ? ItemFlowMode.ALL : filter.mode();
        if (mode == ItemFlowMode.BUY) {
            query.eq("sale_enabled", true);
        } else if (mode == ItemFlowMode.RENT) {
            query.eq("rent_enabled", true);
        }

        if (minPrice != null || maxPrice != null) {
            if (mode == ItemFlowMode.RENT) {
                query.ge(minPrice != null, "daily_rent", minPrice)
                        .le(maxPrice != null, "daily_rent", maxPrice);
            } else {
                query.eq("sale_enabled", true)
                        .ge(minPrice != null, "sale_price", minPrice)
                        .le(maxPrice != null, "sale_price", maxPrice);
            }
        }

        ItemSort sort = filter.sort() == null ? ItemSort.LATEST : filter.sort();
        if (sort == ItemSort.PRICE_ASC || sort == ItemSort.PRICE_DESC) {
            boolean asc = sort == ItemSort.PRICE_ASC;
            if (mode == ItemFlowMode.RENT) {
                if (asc) query.orderByAsc("daily_rent"); else query.orderByDesc("daily_rent");
            } else {
                if (asc) query.orderByAsc("COALESCE(sale_price, daily_rent)");
                else query.orderByDesc("COALESCE(sale_price, daily_rent)");
            }
        }
        query.orderByDesc("created_at", "id");

        Page<BizItem> page = itemMapper.selectPage(new Page<>(filter.page(), filter.size()), query);
        return PageResponse.of(page, buildSummaries(page.getRecords(), viewerId));
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemSummaryResponse> listMine(Long userId, ItemStatus status, int pageNum, int size) {
        LambdaQueryWrapper<BizItem> query = new LambdaQueryWrapper<BizItem>()
                .eq(BizItem::getOwnerId, userId)
                .eq(status != null, BizItem::getStatus, status)
                .orderByDesc(BizItem::getCreatedAt, BizItem::getId);
        Page<BizItem> page = itemMapper.selectPage(new Page<>(pageNum, size), query);
        return PageResponse.of(page, buildSummaries(page.getRecords(), null));
    }

    @Transactional(readOnly = true)
    public PageResponse<ItemSummaryResponse> listFavorites(Long userId, int pageNum, int size) {
        Page<BizFavorite> favoritePage = favoriteMapper.selectPage(new Page<>(pageNum, size),
                new LambdaQueryWrapper<BizFavorite>()
                        .eq(BizFavorite::getUserId, userId)
                        .orderByDesc(BizFavorite::getCreatedAt, BizFavorite::getId));
        List<Long> itemIds = favoritePage.getRecords().stream().map(BizFavorite::getItemId).toList();
        if (itemIds.isEmpty()) {
            return PageResponse.of(favoritePage, List.of());
        }
        Map<Long, BizItem> byId = itemMapper.selectBatchIds(itemIds).stream()
                .collect(Collectors.toMap(BizItem::getId, item -> item));
        List<BizItem> ordered = itemIds.stream().map(byId::get).filter(java.util.Objects::nonNull).toList();
        return PageResponse.of(favoritePage, buildSummaries(ordered, userId));
    }

    @Transactional
    public void favorite(Long userId, Long itemId) {
        accessService.requireActiveUser(userId);
        BizItem item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() != ItemStatus.ON_SHELF) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "仅上架中的物品可以收藏");
        }
        BizFavorite favorite = new BizFavorite();
        favorite.setUserId(userId);
        favorite.setItemId(itemId);
        favorite.setCreatedAt(LocalDateTime.now());
        try {
            favoriteMapper.insert(favorite);
        } catch (DuplicateKeyException ignored) {
            // 幂等收藏：重复点击保持成功语义。
        }
    }

    @Transactional
    public void unfavorite(Long userId, Long itemId) {
        favoriteMapper.delete(new LambdaQueryWrapper<BizFavorite>()
                .eq(BizFavorite::getUserId, userId)
                .eq(BizFavorite::getItemId, itemId));
    }

    @Transactional
    public ItemDetailResponse getDetail(Long viewerId, Long itemId) {
        BizItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "物品不存在");
        }
        SysUser viewer = viewerId == null ? null : userMapper.selectById(viewerId);
        boolean privileged = viewer != null && (item.getOwnerId().equals(viewerId) || viewer.getRole() == UserRole.ADMIN);
        boolean publiclyVisible = item.getStatus() == ItemStatus.ON_SHELF || item.getStatus() == ItemStatus.SOLD;
        if (!publiclyVisible && !privileged) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "物品不存在或暂不可见");
        }
        if (item.getStatus() == ItemStatus.ON_SHELF && !item.getOwnerId().equals(viewerId)) {
            itemMapper.incrementViewCount(itemId);
            item = itemMapper.selectById(itemId);
        }

        List<ItemSummaryResponse> summaries = buildSummaries(List.of(item), viewerId);
        List<String> imageUrls = imageMapper.selectList(new LambdaQueryWrapper<BizItemImage>()
                        .eq(BizItemImage::getItemId, itemId)
                        .orderByAsc(BizItemImage::getSortOrder, BizItemImage::getId))
                .stream().map(BizItemImage::getImageUrl).toList();
        SysUser owner = userMapper.selectById(item.getOwnerId());
        SellerBriefResponse ownerBrief = SellerBriefResponse.from(owner);
        List<ReviewBriefResponse> reviews = jdbcTemplate.query("""
                        SELECT u.nickname, r.score, r.content, r.created_at
                        FROM biz_review r
                        JOIN sys_user u ON u.id = r.reviewer_id
                        WHERE r.item_id = ?
                        ORDER BY r.created_at DESC
                        LIMIT 10
                        """,
                (rs, rowNum) -> new ReviewBriefResponse(
                        rs.getString("nickname"), rs.getInt("score"), rs.getString("content"),
                        rs.getObject("created_at", LocalDateTime.class)),
                itemId);

        boolean editableStatus = item.getStatus() == ItemStatus.ON_SHELF
                || item.getStatus() == ItemStatus.OFF_SHELF || item.getStatus() == ItemStatus.DRAFT;
        boolean canEdit = viewer != null && item.getOwnerId().equals(viewerId)
                && viewer.getIdentityStatus() == IdentityStatus.VERIFIED
                && editableStatus && !summaries.getFirst().occupied();
        return new ItemDetailResponse(
                summaries.getFirst(), item.getDescription(), item.getPickupLocation(), imageUrls,
                ownerBrief, reviews, canEdit);
    }

    @Transactional(readOnly = true)
    public List<TagResponse> listTags() {
        return tagMapper.selectList(new LambdaQueryWrapper<ItemTag>()
                        .orderByAsc(ItemTag::getName))
                .stream().map(TagResponse::from).toList();
    }

    private void updateStatus(BizItem item, ItemStatus nextStatus) {
        int updated = itemMapper.update(null, new LambdaUpdateWrapper<BizItem>()
                .eq(BizItem::getId, item.getId())
                .eq(BizItem::getVersion, item.getVersion())
                .set(BizItem::getStatus, nextStatus)
                .set(BizItem::getVersion, item.getVersion() + 1)
                .set(BizItem::getUpdatedAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BizException(ErrorCode.RESOURCE_CONFLICT);
        }
    }

    private int updateItemContent(BizItem item, PreparedItem prepared) {
        LambdaUpdateWrapper<BizItem> update = new LambdaUpdateWrapper<BizItem>()
                .eq(BizItem::getId, item.getId())
                .eq(BizItem::getVersion, item.getVersion())
                .set(BizItem::getCategoryId, prepared.categoryId())
                .set(BizItem::getTitle, prepared.title())
                .set(BizItem::getDescription, prepared.description())
                .set(BizItem::getConditionLevel, prepared.conditionLevel())
                .set(BizItem::getCampus, prepared.campus())
                .set(BizItem::getPickupLocation, prepared.pickupLocation())
                .set(BizItem::getSaleEnabled, prepared.saleEnabled())
                .set(BizItem::getSalePrice, prepared.salePrice())
                .set(BizItem::getRentEnabled, prepared.rentEnabled())
                .set(BizItem::getDailyRent, prepared.dailyRent())
                .set(BizItem::getDepositAmount, prepared.depositAmount())
                .set(BizItem::getVersion, item.getVersion() + 1)
                .set(BizItem::getUpdatedAt, LocalDateTime.now());
        return itemMapper.update(null, update);
    }

    private PreparedItem validateRequest(ItemUpsertRequest request, SysUser owner) {
        if (!request.saleEnabled() && !request.rentEnabled()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "买断与租借至少开放一种");
        }
        if (request.saleEnabled() && (request.salePrice() == null || request.salePrice().signum() <= 0)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "开放买断时必须填写大于 0 的售价");
        }
        if (request.rentEnabled() && (request.dailyRent() == null || request.dailyRent().signum() <= 0)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "开放租借时必须填写大于 0 的日租金");
        }
        ItemCategory category = categoryMapper.selectById(request.categoryId());
        if (category == null || !Boolean.TRUE.equals(category.getEnabled())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "物品分类不存在或已停用");
        }

        BigDecimal salePrice = request.saleEnabled() ? request.salePrice() : null;
        BigDecimal dailyRent = request.rentEnabled() ? request.dailyRent() : null;
        BigDecimal deposit = request.rentEnabled()
                ? (request.depositAmount() == null ? BigDecimal.ZERO : request.depositAmount())
                : BigDecimal.ZERO;
        String campus = normalizeNullable(request.campus()) != null
                ? request.campus().trim() : owner.getCampus();
        List<String> tags = normalizeTags(request.tags());
        List<String> images = request.images() == null ? List.of()
                : request.images().stream().map(String::trim).distinct().toList();

        return new PreparedItem(
                category.getId(), request.title().trim(), normalizeNullable(request.description()),
                request.conditionLevel(), campus, normalizeNullable(request.pickupLocation()),
                request.saleEnabled(), salePrice, request.rentEnabled(), dailyRent, deposit, tags, images);
    }

    private List<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String rawTag : rawTags) {
            String tag = rawTag == null ? "" : rawTag.trim();
            if (!tag.matches("[\\u4e00-\\u9fa5A-Za-z0-9_-]{1,16}")) {
                throw new BizException(ErrorCode.BAD_REQUEST, "标签仅支持中文、字母、数字、下划线或短横线，长度 1-16 位");
            }
            unique.add(tag);
        }
        if (unique.size() > 6) {
            throw new BizException(ErrorCode.BAD_REQUEST, "每件物品最多添加 6 个不同标签");
        }
        return List.copyOf(unique);
    }

    private void replaceRelations(Long itemId, List<String> tagNames, List<String> imageUrls) {
        imageMapper.delete(new LambdaQueryWrapper<BizItemImage>().eq(BizItemImage::getItemId, itemId));
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < imageUrls.size(); i++) {
            BizItemImage image = new BizItemImage();
            image.setItemId(itemId);
            image.setImageUrl(imageUrls.get(i));
            image.setSortOrder(i);
            image.setCreatedAt(now);
            imageMapper.insert(image);
        }

        jdbcTemplate.update("DELETE FROM biz_item_tag WHERE item_id = ?", itemId);
        for (String tagName : tagNames) {
            Long tagId = findOrCreateTag(tagName);
            jdbcTemplate.update("INSERT INTO biz_item_tag (item_id, tag_id) VALUES (?, ?)", itemId, tagId);
        }
    }

    private Long findOrCreateTag(String name) {
        ItemTag existing = tagMapper.selectOne(new LambdaQueryWrapper<ItemTag>().eq(ItemTag::getName, name));
        if (existing != null) {
            return existing.getId();
        }
        ItemTag tag = new ItemTag();
        tag.setName(name);
        try {
            tagMapper.insert(tag);
            return tag.getId();
        } catch (DuplicateKeyException ex) {
            ItemTag concurrent = tagMapper.selectOne(new LambdaQueryWrapper<ItemTag>().eq(ItemTag::getName, name));
            return concurrent.getId();
        }
    }

    private List<ItemSummaryResponse> buildSummaries(List<BizItem> items, Long viewerId) {
        if (items.isEmpty()) {
            return List.of();
        }
        List<Long> itemIds = items.stream().map(BizItem::getId).toList();
        Set<Long> categoryIds = items.stream().map(BizItem::getCategoryId).collect(Collectors.toSet());
        Map<Long, String> categoryNames = categoryMapper.selectBatchIds(categoryIds).stream()
                .collect(Collectors.toMap(ItemCategory::getId, ItemCategory::getName));

        List<BizItemImage> allImages = imageMapper.selectList(new LambdaQueryWrapper<BizItemImage>()
                .in(BizItemImage::getItemId, itemIds)
                .orderByAsc(BizItemImage::getSortOrder, BizItemImage::getId));
        Map<Long, String> coverByItem = new LinkedHashMap<>();
        for (BizItemImage image : allImages) {
            coverByItem.putIfAbsent(image.getItemId(), image.getImageUrl());
        }

        String placeholders = String.join(",", itemIds.stream().map(id -> "?").toList());
        List<TagRow> tagRows = jdbcTemplate.query(
                "SELECT item_id, tag_id FROM biz_item_tag WHERE item_id IN (" + placeholders + ") ORDER BY tag_id",
                (rs, rowNum) -> new TagRow(rs.getLong("item_id"), rs.getLong("tag_id")),
                itemIds.toArray());
        Set<Long> tagIds = tagRows.stream().map(TagRow::tagId).collect(Collectors.toSet());
        Map<Long, String> tagNames = tagIds.isEmpty() ? Map.of()
                : tagMapper.selectBatchIds(tagIds).stream().collect(Collectors.toMap(ItemTag::getId, ItemTag::getName));
        Map<Long, List<String>> tagsByItem = new HashMap<>();
        for (TagRow row : tagRows) {
            String name = tagNames.get(row.tagId());
            if (name != null) {
                tagsByItem.computeIfAbsent(row.itemId(), key -> new ArrayList<>()).add(name);
            }
        }

        Set<Long> occupiedIds = occupancyMapper.selectList(new LambdaQueryWrapper<BizItemOccupancy>()
                        .in(BizItemOccupancy::getItemId, itemIds))
                .stream().map(BizItemOccupancy::getItemId).collect(Collectors.toSet());
        Set<Long> favoriteIds = viewerId == null ? Set.of()
                : favoriteMapper.selectList(new LambdaQueryWrapper<BizFavorite>()
                        .eq(BizFavorite::getUserId, viewerId)
                        .in(BizFavorite::getItemId, itemIds))
                .stream().map(BizFavorite::getItemId).collect(Collectors.toSet());

        List<ItemSummaryResponse> result = new ArrayList<>(items.size());
        for (BizItem item : items) {
            result.add(new ItemSummaryResponse(
                    item.getId(), item.getTitle(), item.getCategoryId(), categoryNames.get(item.getCategoryId()),
                    item.getConditionLevel(), item.getCampus(), coverByItem.get(item.getId()),
                    item.getSaleEnabled(), item.getSalePrice(), item.getRentEnabled(), item.getDailyRent(),
                    item.getDepositAmount(), item.getStatus(), occupiedIds.contains(item.getId()),
                    viewerId == null ? null : favoriteIds.contains(item.getId()), item.getViewCount(),
                    tagsByItem.getOrDefault(item.getId(), List.of()), item.getCreatedAt()));
        }
        return result;
    }

    private BizItem requireOwnedItemForUpdate(Long userId, Long itemId) {
        BizItem item = itemMapper.selectByIdForUpdate(itemId);
        if (item == null) {
            throw new BizException(ErrorCode.RESOURCE_NOT_FOUND, "物品不存在");
        }
        if (!item.getOwnerId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能操作自己发布的物品");
        }
        return item;
    }

    private boolean isOccupied(Long itemId) {
        return occupancyMapper.selectCount(new LambdaQueryWrapper<BizItemOccupancy>()
                .eq(BizItemOccupancy::getItemId, itemId)) > 0;
    }

    private BigDecimal nonNegativeOrNull(BigDecimal value) {
        if (value != null && value.signum() < 0) {
            throw new BizException(ErrorCode.BAD_REQUEST, "价格区间不能为负数");
        }
        return value;
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record PreparedItem(
            Long categoryId, String title, String description, ConditionLevel conditionLevel,
            String campus, String pickupLocation, Boolean saleEnabled, BigDecimal salePrice,
            Boolean rentEnabled, BigDecimal dailyRent, BigDecimal depositAmount,
            List<String> tags, List<String> images
    ) {
    }

    private record TagRow(Long itemId, Long tagId) {
    }

    private void applyPrepared(BizItem item, PreparedItem prepared) {
        item.setCategoryId(prepared.categoryId());
        item.setTitle(prepared.title());
        item.setDescription(prepared.description());
        item.setConditionLevel(prepared.conditionLevel());
        item.setCampus(prepared.campus());
        item.setPickupLocation(prepared.pickupLocation());
        item.setSaleEnabled(prepared.saleEnabled());
        item.setSalePrice(prepared.salePrice());
        item.setRentEnabled(prepared.rentEnabled());
        item.setDailyRent(prepared.dailyRent());
        item.setDepositAmount(prepared.depositAmount());
    }
}
