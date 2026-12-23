ALTER TABLE sys_user ADD COLUMN identity_review_note VARCHAR(500);
ALTER TABLE sys_user ADD COLUMN identity_reviewed_at DATETIME;
ALTER TABLE sys_user ADD COLUMN identity_reviewed_by BIGINT;

CREATE TABLE item_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(16) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_item_tag_name UNIQUE (name)
);

CREATE TABLE biz_item_tag (
    item_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (item_id, tag_id),
    CONSTRAINT fk_item_tag_item FOREIGN KEY (item_id) REFERENCES biz_item (id) ON DELETE CASCADE,
    CONSTRAINT fk_item_tag_tag FOREIGN KEY (tag_id) REFERENCES item_tag (id) ON DELETE CASCADE
);

CREATE INDEX idx_item_tag_tag ON biz_item_tag (tag_id);
