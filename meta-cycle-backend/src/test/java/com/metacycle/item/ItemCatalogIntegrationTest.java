package com.metacycle.item;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
class ItemCatalogIntegrationTest {

    private static final AtomicLong STUDENT_SEQUENCE = new AtomicLong(31000000L);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldEnforceVerifiedIdentityAndBusinessRulesForPublishing() throws Exception {
        TestUser pendingUser = registerUser(false);
        Map<String, Object> valid = baseItem("普通高等数学");

        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", bearer(pendingUser.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(valid)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40301));

        TestUser verifiedUser = registerUser(true);
        Map<String, Object> noMode = new HashMap<>(valid);
        noMode.put("saleEnabled", false);
        noMode.put("rentEnabled", false);
        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", bearer(verifiedUser.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(noMode)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));

        Map<String, Object> missingSalePrice = new HashMap<>(valid);
        missingSalePrice.put("salePrice", null);
        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", bearer(verifiedUser.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(missingSalePrice)))
                .andExpect(status().isBadRequest());

        Map<String, Object> invalidTag = new HashMap<>(valid);
        invalidTag.put("tags", List.of("bad tag!"));
        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", bearer(verifiedUser.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(invalidTag)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/items")).andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void shouldCreateEditClearFieldsAndManageShelfLifecycle() throws Exception {
        TestUser owner = registerUser(true);
        TestUser stranger = registerUser(true);
        Map<String, Object> payload = baseItem("微积分讲义双模式");
        payload.put("rentEnabled", true);
        payload.put("dailyRent", "8.50");
        payload.put("depositAmount", "60.00");
        payload.put("tags", List.of("考研", "我的标签", "考研"));
        payload.put("images", List.of("/uploads/items/a.png", "/uploads/items/b.png"));

        MvcResult createResult = mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.status").value("ON_SHELF"))
                .andExpect(jsonPath("$.data.summary.tags.length()").value(2))
                .andExpect(jsonPath("$.data.imageUrls.length()").value(2))
                .andExpect(jsonPath("$.data.owner.studentNo").doesNotExist())
                .andExpect(jsonPath("$.data.owner.phone").doesNotExist())
                .andReturn();
        JsonNode created = readData(createResult);
        long itemId = created.path("summary").path("id").asLong();
        int initialVersion = jdbcTemplate.queryForObject("SELECT version FROM biz_item WHERE id = ?", Integer.class, itemId);

        Map<String, Object> update = new HashMap<>(payload);
        update.put("saleEnabled", false);
        update.put("salePrice", null);
        update.put("dailyRent", "10.00");
        update.put("description", null);

        mockMvc.perform(put("/api/v1/items/" + itemId)
                        .header("Authorization", bearer(stranger.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(update)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/items/" + itemId)
                        .header("Authorization", bearer(owner.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.salePrice").doesNotExist())
                .andExpect(jsonPath("$.data.summary.dailyRent").value(10.0))
                .andExpect(jsonPath("$.data.description").doesNotExist());

        Map<String, Object> priceRow = jdbcTemplate.queryForMap("SELECT sale_price, deposit_amount FROM biz_item WHERE id = ?", itemId);
        assertThat(priceRow.get("sale_price")).isNull();
        assertThat(((Number) priceRow.get("deposit_amount")).doubleValue()).isEqualTo(60.0);
        assertThat(jdbcTemplate.queryForObject("SELECT version FROM biz_item WHERE id = ?", Integer.class, itemId))
                .isEqualTo(initialVersion + 1);

        mockMvc.perform(post("/api/v1/items/" + itemId + "/off-shelf")
                        .header("Authorization", bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.status").value("OFF_SHELF"));

        mockMvc.perform(get("/api/v1/items/" + itemId))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/items/" + itemId).header("Authorization", bearer(owner.token())))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/items/" + itemId + "/relist")
                        .header("Authorization", bearer(owner.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.status").value("ON_SHELF"));
    }

    @Test
    void shouldSearchFilterSortPaginateAndExcludeOccupiedItems() throws Exception {
        TestUser seller = registerUser(true);
        String tokenWord = "星芒器材" + STUDENT_SEQUENCE.incrementAndGet();

        createItem(seller, itemForScenario(tokenWord + "-A 单反套机", 120, null, "东校区", "BRAND_NEW", 2));
        Long itemB = createItem(seller, itemForScenario(tokenWord + "-B 微距镜头", 60, null, "主校区", "GOOD", 1));
        Long itemC = createItem(seller, itemForScenario(tokenWord + "-C 补光灯租借", null, 15, "主校区", "LIKE_NEW", 2));

        MvcResult rentResult = mockMvc.perform(get("/api/v1/items")
                        .param("keyword", tokenWord).param("mode", "RENT")
                        .param("minPrice", "10").param("maxPrice", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andReturn();
        assertThat(readData(rentResult).path("records").get(0).path("id").asLong()).isEqualTo(itemC);

        MvcResult buySorted = mockMvc.perform(get("/api/v1/items")
                        .param("keyword", tokenWord).param("mode", "BUY").param("sort", "PRICE_ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andReturn();
        JsonNode buyRecords = readData(buySorted).path("records");
        assertThat(buyRecords.get(0).path("salePrice").decimalValue().intValue()).isEqualTo(60);
        assertThat(buyRecords.get(1).path("salePrice").decimalValue().intValue()).isEqualTo(120);

        mockMvc.perform(get("/api/v1/items").param("keyword", tokenWord).param("campus", "东校区"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1));

        mockMvc.perform(get("/api/v1/items").param("minPrice", "100").param("maxPrice", "10"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/items").param("sort", "NOT_A_SORT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40000));

        Long buyerId = registerUser(false).id();
        jdbcTemplate.update("""
                INSERT INTO biz_order (order_no, item_id, buyer_id, seller_id, order_type, status, total_amount)
                VALUES (?, ?, ?, ?, 'BUY', 'PENDING_CONFIRM', 60.00)
                """, "OCC-" + itemB, itemB, buyerId, seller.id());
        Long orderId = jdbcTemplate.queryForObject("SELECT id FROM biz_order WHERE order_no = ?", Long.class, "OCC-" + itemB);
        jdbcTemplate.update("INSERT INTO biz_item_occupancy (item_id, order_id, order_type) VALUES (?, ?, 'BUY')", itemB, orderId);

        mockMvc.perform(get("/api/v1/items").param("keyword", tokenWord))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));

        mockMvc.perform(post("/api/v1/items/" + itemB + "/off-shelf").header("Authorization", bearer(seller.token())))
                .andExpect(status().isConflict());
        mockMvc.perform(put("/api/v1/items/" + itemB)
                        .header("Authorization", bearer(seller.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(baseItem(tokenWord + "-修改"))))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldSupportFavoritesAndExposeReviewsWithoutPrivateContact() throws Exception {
        TestUser owner = registerUser(true);
        TestUser viewer = registerUser(false);
        jdbcTemplate.update("UPDATE sys_user SET phone = '13911112222' WHERE id = ?", owner.id);
        Map<String, Object> itemPayload = baseItem("可看评价的桌面台灯");
        itemPayload.put("images", List.of());
        Long itemId = createItem(owner, itemPayload);

        mockMvc.perform(put("/api/v1/items/" + itemId + "/favorite").header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/items/" + itemId + "/favorite").header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/me/favorites").header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].favorited").value(true));

        jdbcTemplate.update("""
                INSERT INTO biz_order (order_no, item_id, buyer_id, seller_id, order_type, status, total_amount)
                VALUES (?, ?, ?, ?, 'BUY', 'COMPLETED', 88.00)
                """, "R-" + itemId, itemId, viewer.id(), owner.id());
        Long orderId = jdbcTemplate.queryForObject("SELECT id FROM biz_order WHERE order_no = ?", Long.class, "R-" + itemId);
        jdbcTemplate.update("""
                INSERT INTO biz_review (order_id, item_id, reviewer_id, reviewee_id, score, content)
                VALUES (?, ?, ?, ?, 5, '成色符合描述，交付准时')
                """, orderId, itemId, viewer.id(), owner.id());

        mockMvc.perform(get("/api/v1/items/" + itemId).header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.owner.creditScore").isNumber())
                .andExpect(jsonPath("$.data.owner.phone").doesNotExist())
                .andExpect(jsonPath("$.data.owner.studentNo").doesNotExist())
                .andExpect(jsonPath("$.data.recentReviews[0].score").value(5))
                .andExpect(jsonPath("$.data.summary.viewCount").isNumber());

        mockMvc.perform(delete("/api/v1/items/" + itemId + "/favorite").header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/items/" + itemId + "/favorite").header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/me/favorites").header("Authorization", bearer(viewer.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));
    }

    private Map<String, Object> itemForScenario(String title, Integer salePrice, Integer dailyRent,
                                                String campus, String condition, long categoryId) {
        Map<String, Object> payload = baseItem(title);
        payload.put("campus", campus);
        payload.put("conditionLevel", condition);
        payload.put("categoryId", categoryId);
        payload.put("saleEnabled", salePrice != null);
        payload.put("salePrice", salePrice);
        payload.put("rentEnabled", dailyRent != null);
        payload.put("dailyRent", dailyRent);
        return payload;
    }

    private Map<String, Object> baseItem(String title) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("categoryId", 1L);
        payload.put("title", title);
        payload.put("description", "个人闲置，校内当面交付");
        payload.put("conditionLevel", "GOOD");
        payload.put("campus", "主校区");
        payload.put("pickupLocation", "图书馆门口");
        payload.put("saleEnabled", true);
        payload.put("salePrice", "88.00");
        payload.put("rentEnabled", false);
        payload.put("dailyRent", null);
        payload.put("depositAmount", "20.00");
        payload.put("tags", List.of("教材"));
        payload.put("images", List.of());
        return payload;
    }

    private Long createItem(TestUser user, Map<String, Object> payload) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(payload)))
                .andExpect(status().isOk())
                .andReturn();
        return readData(result).path("summary").path("id").asLong();
    }

    private TestUser registerUser(boolean verified) throws Exception {
        String studentNo = String.valueOf(STUDENT_SEQUENCE.incrementAndGet());
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("studentNo", studentNo, "password", "Campus2026"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode userNode = readData(result).path("user");
        Long id = userNode.path("id").asLong();
        if (verified) {
            jdbcTemplate.update("UPDATE sys_user SET identity_status = 'VERIFIED' WHERE id = ?", id);
        }
        return new TestUser(readData(result).path("token").asText(), id);
    }

    private JsonNode readData(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record TestUser(String token, Long id) {
    }
}
