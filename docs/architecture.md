# Metacycle 架构说明

## 1. 工程结构

项目采用单体模块化后端 + 独立前端的双工程结构，个人开发阶段优先降低部署与事务复杂度。

```text
Metacycle/
├── metacycle-backend/       Spring Boot 3.4 + Java 21 + MyBatis-Plus
├── metacycle-frontend/      Vue 3 + TypeScript + Vite + Pinia + Element Plus
├── docs/                    架构与数据库设计文档
├── scripts/                 本地数据库初始化脚本
└── README.md                项目目标、阶段计划与启动说明
```

后端按业务域分包，每个业务域内部遵循 `controller -> service -> mapper -> entity`：

- `common`：统一响应、错误码、全局异常处理、健康检查。
- `config` / `security`：Spring Security、CORS、JWT 生成与校验。
- `user`：账号实体、角色与状态枚举、数据访问。
- `auth`：注册、登录、当前登录人接口与认证服务。
- `catalog`：分类查询等公共基础数据接口。

## 2. 接口与异常约定

- 业务 API 统一前缀 `/api/v1`；健康检查为 `/api/health`。
- 响应格式固定为 `{ code, message, data, timestamp }`，成功 `code = 0`。
- 业务错误继承 `BizException` 并绑定 `ErrorCode`；Controller 不手写 `try-catch`。
- 参数校验使用 Jakarta Validation（`@Valid`），统一返回 HTTP 400 与业务码 `40001`。
- 返回对象使用 DTO/Record，禁止直接序列化 `SysUser` 等包含密码哈希的实体。

## 3. 认证与权限边界

- 密码使用 BCrypt 哈希存储，JWT 默认有效期 120 分钟，通过 `JWT_SECRET` 环境变量覆盖开发密钥。
- 客户端通过 `Authorization: Bearer <token>` 调用受保护接口；服务端无 Session。
- 当前公开接口：注册、登录、健康检查、启用中的物品分类。
- JWT 过滤器每次校验用户账号仍为 `ACTIVE`，账号冻结后已有 Token 也不能继续访问。
- 账号状态（`ACTIVE / FROZEN / DEACTIVATED`）与校园认证状态（`PENDING / VERIFIED / REJECTED`）分离：注册后允许登录浏览，第二、四阶段实现发布/下单前必须检查 `identityStatus = VERIFIED`。
- 管理员角色使用 `UserRole.ADMIN`，后台接口在第四阶段通过方法级 `@PreAuthorize("hasRole('ADMIN')")` 收口。

## 4. 前端分层与状态

- `src/api`：Axios 实例、Token 请求头注入、错误规范化与具体 API。
- `src/stores`：Pinia 认证状态；Token 持久化在 `localStorage`，用户资料在路由守卫按需拉取。
- `src/router`：路由懒加载、登录回跳、`meta.requiresAuth` 页面守卫。
- UI 组件通过 `unplugin-vue-components` 按需引入，减少首屏体积。
- Vite 开发服务器将 `/api` 代理到 `http://localhost:8080`，避免浏览器跨域阻碍本地联调。

## 5. 后续核心一致性规则（第二、三阶段实施）

1. **买断与租借共用物品档案**：均引用 `biz_item`，金额、租金和押金在下单时快照进 `biz_order`，后续改价不影响历史订单。
2. **有效订单互斥**：创建订单与插入 `biz_item_occupancy` 在同一事务完成。占用表以 `item_id` 为主键，数据库保证同一件物品最多一条有效占用，避免仅靠“先查后插”产生并发穿透。
3. **乐观锁与状态机**：`biz_item` 和 `biz_order` 均带 `version` 字段；状态只允许按既定状态机迁移，每次迁移写入 `biz_order_status_log`。
4. **隐私脱敏**：检索、详情、公开评价接口只返回昵称、头像和公开信用信息；学号完整值、电话、凭证地址只允许本人与授权管理员访问。
5. **注销保留审计**：用户注销将 `account_status` 改为 `DEACTIVATED` 并清理个人敏感字段，不物理删除历史订单参与方，保证纠纷追溯链不断裂。
