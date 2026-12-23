# 数据库设计（V1–V4）

## 1. 基本约定

- 生产数据库：MySQL 8.4，`utf8mb4` / `utf8mb4_unicode_ci`；本地预览与测试可用 H2 的 MySQL 兼容模式执行同一 Flyway 脚本。
- 主键统一 `BIGINT AUTO_INCREMENT`；业务订单号使用独立唯一字段 `order_no`，不暴露自增 ID 作为订单号。
- 金额统一 `DECIMAL(10, 2)`，禁止用浮点数；日期用 `DATE`，时间点用 `DATETIME`。
- 状态字段使用 `VARCHAR` 存枚举名，便于状态演进和跨数据库测试；合法状态由后端枚举/状态机约束。
- 表结构由 Flyway 迁移版本管理，禁止手工改线上表结构后不补迁移脚本。

## 2. 数据表总览

| 表名 | 用途 | 关键约束/索引 |
| --- | --- | --- |
| `sys_user` | 账号、校园认证、角色、冻结/注销、信用分 | `student_no` 唯一；`identity_status`、`account_status` 索引 |
| `item_category` | 多级物品分类 | 分类名唯一，支持父分类自关联 |
| `biz_item` | 物品唯一档案（买断/租借共用） | `version` 乐观锁；分类+状态、所有人、校区、时间索引 |
| `biz_item_image` | 物品多图与展示顺序 | `(item_id, sort_order)` 索引，随物品级联清理 |
| `biz_favorite` | 用户收藏 | `(user_id, item_id)` 联合唯一防重复收藏 |
| `biz_order` | 买断/租借统一订单与价格快照 | `order_no` 唯一；物品、买卖双方与状态、归还日索引 |
| `biz_item_occupancy` | 当前有效订单占用 | **`item_id` 主键**，数据库级保证一物品最多一笔占用 |
| `biz_order_status_log` | 订单状态变更审计 | `(order_id, created_at)` 索引，记录操作人和动作 |
| `biz_rental_extension` | 续租申请与审核 | `(order_id, status)` 索引，保存旧/新归还日与补交租金 |
| `biz_message` | 围绕物品/订单的站内沟通与图片消息 | 接收人未读索引、物品会话索引；系统通知也可通过该表或通知表投递 |
| `biz_notification` | 审核、归还提醒、状态变更通知 | `(user_id, is_read, created_at)` 索引，支持业务跳转 |
| `biz_review` | 订单完成后双向评价 | `(order_id, reviewer_id)` 唯一，评分 `CHECK (1..5)` |
| `biz_report` | 物品、用户、订单举报与处理 | 状态索引与目标索引，记录处理人和处理结论 |
| `biz_dispute` | 逾期/损坏等订单纠纷裁定 | `order_id` 唯一，记录证据、裁定与押金扣减 |
| `item_tag` / `biz_item_tag` | 标签字典与物品多标签关系 | 标签名唯一；`biz_item_tag` 以 `(item_id, tag_id)` 为复合主键（V3 新增） |

V3 同时为 `sys_user` 增加 `identity_review_note`、`identity_reviewed_at`、`identity_reviewed_by` 三个审核留痕字段；V4 预置 12 个常用标签。所有增量迁移在 H2 MySQL 兼容模式与 MySQL 8.4 上使用同一 Flyway 脚本。

## 3. 核心关系

```mermaid
erDiagram
    sys_user ||--o{ biz_item : publishes
    item_category ||--o{ biz_item : classifies
    biz_item ||--o{ biz_item_image : contains
    sys_user ||--o{ biz_favorite : adds
    biz_item ||--o{ biz_favorite : receives
    biz_item ||--o{ biz_order : ordered_as
    sys_user ||--o{ biz_order : buyer_or_seller
    biz_item ||--o| biz_item_occupancy : currently_occupied_by
    biz_order ||--o| biz_item_occupancy : holds
    biz_order ||--o{ biz_order_status_log : audited_by
    biz_order ||--o{ biz_rental_extension : extends
    biz_order ||--o{ biz_review : reviewed_in
    biz_order ||--o| biz_dispute : disputed_in
```

## 4. 订单状态模型（为第三阶段预埋）

### 4.1 买断（`order_type = BUY`）

`PENDING_CONFIRM`（待卖家确认/议价确认） → `WAITING_HANDOVER`（待线下交付） → 买家确认收货 → `PENDING_REVIEW`（待评价） → `COMPLETED`

### 4.2 租借（`order_type = RENT`）

`PENDING_CONFIRM` → `WAITING_HANDOVER`（待交付并确认起租） → `IN_RENT`（租用中） → `PENDING_RETURN`（待归还核验，可选中间态） → 卖家确认归还 → `PENDING_REVIEW` → `COMPLETED`

### 4.3 异常分支

- 取消/关闭：未交付前按规则进入 `CANCELLED` 或 `CLOSED`，释放 `biz_item_occupancy`。
- 逾期：保留订单原状态记录，结合 `expected_return_date` 判断逾期并触发通知；产生争议时进入 `DISPUTED`，关联 `biz_dispute`。
- 互斥事务：下单事务内依次执行“校验卖家/校园认证与物品上架状态 → 写订单（乐观锁版本） → 写占用表 → 写初始状态日志”。占用主键冲突统一转换为“物品已被其他订单占用”，回滚整笔订单。
- 租期可重叠问题：README 当前非功能要求为“不能同时被两笔有效订单占用”，V1 按整件占用互斥实现；若后续允许预约未来租期，再单独引入日期段冲突校验，不与当前占用表混用。
