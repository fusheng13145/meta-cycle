-- 第三阶段：匹配时间用于联系方式可见边界，续租审核意见与提醒去重查询索引。
ALTER TABLE biz_order ADD COLUMN matched_at DATETIME NULL;
ALTER TABLE biz_rental_extension ADD COLUMN review_note VARCHAR(500) NULL;

CREATE INDEX idx_notification_biz_lookup
    ON biz_notification (notification_type, biz_type, biz_id, user_id);
