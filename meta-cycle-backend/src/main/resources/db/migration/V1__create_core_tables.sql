CREATE TABLE sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_no VARCHAR(20) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname VARCHAR(40) NOT NULL,
    avatar_url VARCHAR(500),
    phone VARCHAR(20),
    campus VARCHAR(64),
    common_location VARCHAR(128),
    credential_url VARCHAR(500),
    identity_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    account_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    credit_score INT NOT NULL DEFAULT 100,
    last_login_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sys_user_student_no UNIQUE (student_no)
);

CREATE INDEX idx_sys_user_identity_status ON sys_user (identity_status);

CREATE TABLE item_category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT,
    name VARCHAR(50) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_item_category_name UNIQUE (name),
    CONSTRAINT fk_item_category_parent FOREIGN KEY (parent_id) REFERENCES item_category (id)
);

CREATE TABLE biz_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    description VARCHAR(2000),
    condition_level VARCHAR(20) NOT NULL,
    campus VARCHAR(64),
    pickup_location VARCHAR(128),
    sale_enabled TINYINT NOT NULL DEFAULT 0,
    sale_price DECIMAL(10, 2),
    rent_enabled TINYINT NOT NULL DEFAULT 0,
    daily_rent DECIMAL(10, 2),
    deposit_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    version INT NOT NULL DEFAULT 0,
    view_count INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_item_owner FOREIGN KEY (owner_id) REFERENCES sys_user (id),
    CONSTRAINT fk_item_category FOREIGN KEY (category_id) REFERENCES item_category (id)
);

CREATE INDEX idx_item_category_status ON biz_item (category_id, status);
CREATE INDEX idx_item_owner ON biz_item (owner_id);
CREATE INDEX idx_item_campus ON biz_item (campus);
CREATE INDEX idx_item_created_at ON biz_item (created_at);

CREATE TABLE biz_item_image (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_item_image_item FOREIGN KEY (item_id) REFERENCES biz_item (id) ON DELETE CASCADE
);

CREATE INDEX idx_item_image_item ON biz_item_image (item_id, sort_order);

CREATE TABLE biz_favorite (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_favorite_user_item UNIQUE (user_id, item_id),
    CONSTRAINT fk_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_favorite_item FOREIGN KEY (item_id) REFERENCES biz_item (id) ON DELETE CASCADE
);

CREATE TABLE biz_order (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(32) NOT NULL,
    item_id BIGINT NOT NULL,
    buyer_id BIGINT NOT NULL,
    seller_id BIGINT NOT NULL,
    order_type VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    sale_price DECIMAL(10, 2),
    rent_days INT,
    daily_rent DECIMAL(10, 2),
    rent_amount DECIMAL(10, 2),
    deposit_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(10, 2) NOT NULL,
    expected_return_date DATE,
    delivery_campus VARCHAR(64),
    delivery_location VARCHAR(128),
    agreed_delivery_at DATETIME,
    buyer_confirmed_at DATETIME,
    seller_confirmed_at DATETIME,
    returned_at DATETIME,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_order_no UNIQUE (order_no),
    CONSTRAINT fk_order_item FOREIGN KEY (item_id) REFERENCES biz_item (id),
    CONSTRAINT fk_order_buyer FOREIGN KEY (buyer_id) REFERENCES sys_user (id),
    CONSTRAINT fk_order_seller FOREIGN KEY (seller_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_order_item_status ON biz_order (item_id, status);
CREATE INDEX idx_order_buyer_status ON biz_order (buyer_id, status);
CREATE INDEX idx_order_seller_status ON biz_order (seller_id, status);
CREATE INDEX idx_order_return_date ON biz_order (expected_return_date, status);

-- 一条物品最多存在一条占用记录；订单结束或取消时在同事务内删除，靠主键实现数据库级互斥。
CREATE TABLE biz_item_occupancy (
    item_id BIGINT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    order_type VARCHAR(16) NOT NULL,
    occupied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_occupancy_order UNIQUE (order_id),
    CONSTRAINT fk_occupancy_item FOREIGN KEY (item_id) REFERENCES biz_item (id),
    CONSTRAINT fk_occupancy_order FOREIGN KEY (order_id) REFERENCES biz_order (id) ON DELETE CASCADE
);

CREATE TABLE biz_order_status_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    operator_id BIGINT,
    action_type VARCHAR(40) NOT NULL,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_status_log_order FOREIGN KEY (order_id) REFERENCES biz_order (id) ON DELETE CASCADE,
    CONSTRAINT fk_status_log_operator FOREIGN KEY (operator_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_status_log_order ON biz_order_status_log (order_id, created_at);

CREATE TABLE biz_rental_extension (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    applicant_id BIGINT NOT NULL,
    old_return_date DATE NOT NULL,
    new_return_date DATE NOT NULL,
    extra_rent DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewer_id BIGINT,
    reviewed_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_extension_order FOREIGN KEY (order_id) REFERENCES biz_order (id) ON DELETE CASCADE,
    CONSTRAINT fk_extension_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (id),
    CONSTRAINT fk_extension_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_extension_order ON biz_rental_extension (order_id, status);

CREATE TABLE biz_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    item_id BIGINT,
    order_id BIGINT,
    sender_id BIGINT,
    receiver_id BIGINT NOT NULL,
    message_type VARCHAR(20) NOT NULL DEFAULT 'TEXT',
    content VARCHAR(1000) NOT NULL,
    image_url VARCHAR(500),
    is_read TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_message_item FOREIGN KEY (item_id) REFERENCES biz_item (id) ON DELETE SET NULL,
    CONSTRAINT fk_message_order FOREIGN KEY (order_id) REFERENCES biz_order (id) ON DELETE SET NULL,
    CONSTRAINT fk_message_sender FOREIGN KEY (sender_id) REFERENCES sys_user (id) ON DELETE SET NULL,
    CONSTRAINT fk_message_receiver FOREIGN KEY (receiver_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_message_receiver_read ON biz_message (receiver_id, is_read, created_at);
CREATE INDEX idx_message_item ON biz_message (item_id, created_at);

CREATE TABLE biz_notification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    content VARCHAR(1000) NOT NULL,
    notification_type VARCHAR(32) NOT NULL,
    biz_type VARCHAR(32),
    biz_id BIGINT,
    is_read TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
);

CREATE INDEX idx_notification_user_read ON biz_notification (user_id, is_read, created_at);

CREATE TABLE biz_review (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    item_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    reviewee_id BIGINT NOT NULL,
    score INT NOT NULL,
    content VARCHAR(500),
    tags VARCHAR(200),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_review_order_reviewer UNIQUE (order_id, reviewer_id),
    CONSTRAINT ck_review_score CHECK (score BETWEEN 1 AND 5),
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES biz_order (id) ON DELETE CASCADE,
    CONSTRAINT fk_review_item FOREIGN KEY (item_id) REFERENCES biz_item (id),
    CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_id) REFERENCES sys_user (id),
    CONSTRAINT fk_review_reviewee FOREIGN KEY (reviewee_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_review_item ON biz_review (item_id, created_at);
CREATE INDEX idx_review_reviewee ON biz_review (reviewee_id, created_at);

CREATE TABLE biz_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reporter_id BIGINT NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id BIGINT NOT NULL,
    reason_type VARCHAR(32) NOT NULL,
    reason_detail VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    handler_id BIGINT,
    handle_result VARCHAR(1000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    handled_at DATETIME,
    CONSTRAINT fk_report_reporter FOREIGN KEY (reporter_id) REFERENCES sys_user (id),
    CONSTRAINT fk_report_handler FOREIGN KEY (handler_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_report_status ON biz_report (status, created_at);
CREATE INDEX idx_report_target ON biz_report (target_type, target_id);

CREATE TABLE biz_dispute (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    initiator_id BIGINT NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    evidence_urls VARCHAR(2000),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ruling_result VARCHAR(32),
    ruling_detail VARCHAR(2000),
    deposit_forfeit_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    handler_id BIGINT,
    resolved_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_dispute_order UNIQUE (order_id),
    CONSTRAINT fk_dispute_order FOREIGN KEY (order_id) REFERENCES biz_order (id),
    CONSTRAINT fk_dispute_initiator FOREIGN KEY (initiator_id) REFERENCES sys_user (id),
    CONSTRAINT fk_dispute_handler FOREIGN KEY (handler_id) REFERENCES sys_user (id)
);

CREATE INDEX idx_dispute_status ON biz_dispute (status, created_at);
