package com.metacycle.schema;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertThrows;

@ActiveProfiles("test")
@SpringBootTest
@Transactional
class SchemaInvariantTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldAllowOnlyOneActiveOccupancyPerItem() {
        Long ownerId = insertUser("30100001");
        Long buyerId = insertUser("30100002");
        Long categoryId = jdbcTemplate.queryForObject("SELECT id FROM item_category ORDER BY id LIMIT 1", Long.class);

        jdbcTemplate.update("""
                INSERT INTO biz_item (owner_id, category_id, title, condition_level, sale_enabled, sale_price, status)
                VALUES (?, ?, '高等数学教材', 'GOOD', 1, 20.00, 'ON_SHELF')
                """, ownerId, categoryId);
        Long itemId = jdbcTemplate.queryForObject("SELECT id FROM biz_item WHERE title = '高等数学教材'", Long.class);

        Long firstOrderId = insertOrder("ORD-TEST-001", itemId, buyerId, ownerId);
        Long secondOrderId = insertOrder("ORD-TEST-002", itemId, buyerId, ownerId);

        jdbcTemplate.update("INSERT INTO biz_item_occupancy (item_id, order_id, order_type) VALUES (?, ?, 'BUY')",
                itemId, firstOrderId);

        assertThrows(DataIntegrityViolationException.class, () ->
                jdbcTemplate.update("INSERT INTO biz_item_occupancy (item_id, order_id, order_type) VALUES (?, ?, 'BUY')",
                        itemId, secondOrderId));
    }

    @Test
    void shouldRejectOutOfRangeReviewScore() {
        Long ownerId = insertUser("30200001");
        Long buyerId = insertUser("30200002");
        Long categoryId = jdbcTemplate.queryForObject("SELECT id FROM item_category ORDER BY id LIMIT 1", Long.class);
        jdbcTemplate.update("""
                INSERT INTO biz_item (owner_id, category_id, title, condition_level, sale_enabled, sale_price, status)
                VALUES (?, ?, '四六级耳机', 'LIKE_NEW', 1, 30.00, 'ON_SHELF')
                """, ownerId, categoryId);
        Long itemId = jdbcTemplate.queryForObject("SELECT id FROM biz_item WHERE title = '四六级耳机'", Long.class);
        Long orderId = insertOrder("ORD-TEST-101", itemId, buyerId, ownerId);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                INSERT INTO biz_review (order_id, item_id, reviewer_id, reviewee_id, score)
                VALUES (?, ?, ?, ?, 0)
                """, orderId, itemId, buyerId, ownerId));
    }

    private Long insertUser(String studentNo) {
        jdbcTemplate.update("INSERT INTO sys_user (student_no, password_hash, nickname) VALUES (?, 'hash', '测试用户')",
                studentNo);
        return jdbcTemplate.queryForObject("SELECT id FROM sys_user WHERE student_no = ?", Long.class, studentNo);
    }

    private Long insertOrder(String orderNo, Long itemId, Long buyerId, Long sellerId) {
        jdbcTemplate.update("""
                INSERT INTO biz_order (order_no, item_id, buyer_id, seller_id, order_type, status, total_amount, deposit_amount)
                VALUES (?, ?, ?, ?, 'BUY', 'PENDING_CONFIRM', ?, 0.00)
                """, orderNo, itemId, buyerId, sellerId, BigDecimal.TEN);
        return jdbcTemplate.queryForObject("SELECT id FROM biz_order WHERE order_no = ?", Long.class, orderNo);
    }
}
