# 售后占用确认与内部认证加固 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 关闭售后占用确认延迟导致重复退款的窗口，并让内部高风险命令具备调用方隔离、请求体完整性和集群防重放能力。

**Architecture:** `afs_after_sale` 持久化数量占用确认状态，审核和退款只接受已确认售后；operation-support 调用 Trade 后将成功或失败回执交回售后域，所有恢复动作只重放 Outbox 或再次调用领域命令。内部 HTTP 命令按调用方独立密钥验签，签名绑定原始 JSON SHA-256，Trade 使用 Redis `SET NX + TTL` 在所有实例间共享 nonce 状态。

**Tech Stack:** Java 18、Spring Boot 3.3、Spring Security、MyBatis Plus、MySQL 8、Spring Data Redis、RocketMQ、JUnit 5、Mockito。

**Spec:** `.superpowers/sdd/2026-08-29-online-blockers-remaining/task-5-permissions-rereview-5.md`

## Global Constraints

- 不允许审批或退款未确认数量占用的售后单。
- 不允许调用方用其他服务的密钥冒充 `mall-user` 或 `mall-operation-support`。
- 内部签名必须绑定 HTTP method、path、purpose、timestamp、nonce 和原始 Body SHA-256。
- nonce 必须由 Redis 原子占位并设置 5 分钟 TTL；Redis 不可用时内部写命令失败关闭。
- 恢复命令只能重放消息或调用原领域 Service，禁止直接修改订单、退款或资金业务状态。
- DDL 只追加到 `Sql/mall.sql`，同时更新 `Sql/changelog.md`。

---

### Task 1: 内部请求签名与集群防重放

**Files:**
- Modify: `mall-common/src/main/java/com/mall/common/security/InternalServiceRequestSigner.java`
- Create: `mall-common/src/main/java/com/mall/common/security/InternalServiceNonceStore.java`
- Modify: `mall-common/src/main/java/com/mall/common/security/InternalServiceNonceReplayGuard.java`
- Create: `mall-trade/src/main/java/com/mall/trade/config/RedisInternalServiceNonceStore.java`
- Modify: `mall-trade/src/main/java/com/mall/trade/config/InternalTradeCommandAuthenticationFilter.java`
- Modify: `mall-trade/src/main/java/com/mall/trade/config/SecurityConfig.java`
- Modify: `mall-user/src/main/java/com/mall/user/service/impl/TradeOrderItemAfterSaleGateway.java`
- Modify: `mall-operation-support/src/main/java/com/mall/operation/mq/TradeAfterSaleCommandGateway.java`
- Test: `mall-common/src/test/java/com/mall/common/security/InternalServiceRequestSignerTest.java`
- Test: `mall-common/src/test/java/com/mall/common/security/InternalServiceNonceReplayGuardTest.java`
- Test: `mall-trade/src/test/java/com/mall/trade/controller/InternalTradeCommandSecurityTest.java`

**Interfaces:**
- `InternalServiceRequestSigner.sign(..., String bodySha256)` / `verify(..., String bodySha256)`。
- `InternalServiceRequestSigner.sha256(byte[] body)` 返回小写十六进制摘要。
- `InternalServiceNonceStore.claim(String key, Duration ttl)` 只在首次占位时返回 `true`。

- [x] **Step 1: 写失败测试**：验证 Body 任一字段变化后验签失败、operation-support 密钥不能签 mall-user 请求、两个 guard 共享 store 时第二次 nonce 被拒绝、Redis store 使用带 TTL 的 `setIfAbsent`。
- [x] **Step 2: 运行红灯**：`mvn -pl mall-common,mall-trade,mall-user,mall-operation-support -am test -DfailIfNoTests=false`，确认因新签名接口和共享 nonce 行为缺失而失败。
- [x] **Step 3: 最小实现**：调用方先用同一 ObjectMapper 序列化请求，签署 body 摘要并发送原始 JSON；Trade 按路由预期调用方选择独立密钥，缓存请求体后验签；Redis store 原子写入 nonce。
- [x] **Step 4: 运行绿灯**：重复 Step 2，确认新增和既有内部命令测试通过。

### Task 2: 售后占用确认状态与审批/退款门禁

**Files:**
- Modify: `Sql/mall.sql`
- Modify: `Sql/changelog.md`
- Modify: `mall-user/src/main/java/com/mall/user/entity/AfsAfterSale.java`
- Modify: `mall-user/src/main/java/com/mall/user/service/impl/UserAfterSaleServiceImpl.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/entity/AfsAfterSale.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/mapper/AfsAfterSaleMapper.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/service/AfterSaleService.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/service/impl/AfterSaleServiceImpl.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/controller/AfterSaleController.java`
- Create: `mall-api/src/main/java/com/mall/api/aftersale/vo/AfterSaleReservationReceiptVO.java`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/AfterSaleReservationReceiptGateway.java`
- Modify: `mall-operation-support/src/main/java/com/mall/operation/mq/TradeAfterSaleCommandHandler.java`
- Test: `mall-user/src/test/java/com/mall/user/service/impl/UserAfterSaleServiceImplTest.java`
- Test: `mall-aftersale/src/test/java/com/mall/aftersale/service/impl/AfterSaleServiceImplTest.java`
- Test: `mall-operation-support/src/test/java/com/mall/operation/mq/TradeAfterSaleCommandHandlerTest.java`

**Interfaces:**
- `reservation_confirm_status`: `10=待确认`、`20=已确认`、`30=确认失败`。
- `AfterSaleService.recordReservationReceipt(Long id, AfterSaleReservationReceiptVO request)` 幂等记录回执和审计。
- 审批、首次退款、退款失败重试统一调用 `requireReservationConfirmed`。

- [x] **Step 1: 写失败测试**：新申请保存待确认；待确认/失败售后审批和退款均被拒绝；确认成功后允许审批；Trade confirm 失败写失败回执并继续抛错，成功写成功回执。
- [x] **Step 2: 运行红灯**：`mvn -pl mall-api,mall-user,mall-aftersale,mall-operation-support -am test -DfailIfNoTests=false`，确认新字段和行为尚不存在。
- [x] **Step 3: 最小实现**：迁移历史活动售后为已确认，新申请为待确认；回执使用 CAS，失败原因和时间落库并写 `afs_audit_log`；审批和资金动作硬门禁。
- [x] **Step 4: 运行绿灯**：重复 Step 2，确认门禁和回执测试通过。

### Task 3: Outbox/消费死信受审计重放

**Files:**
- Modify: `mall-common/src/main/java/com/mall/common/event/OutboxEventMapper.java`
- Modify: `mall-common/src/main/java/com/mall/common/event/EventConsumeRecord.java`
- Modify: `mall-common/src/main/java/com/mall/common/event/EventConsumeRecordMapper.java`
- Modify: `mall-common/src/main/java/com/mall/common/event/EventConsumerCoordinator.java`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/EventRecoveryService.java`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/EventRecoveryController.java`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/EventRecoveryAudit.java`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/EventRecoveryAuditMapper.java`
- Modify: `Sql/mall.sql`
- Modify: `Sql/changelog.md`
- Test: `mall-common/src/test/java/com/mall/common/event/EventConsumerCoordinatorTest.java`
- Test: `mall-operation-support/src/test/java/com/mall/operation/mq/EventRecoveryServiceTest.java`

**Interfaces:**
- `POST /api/operation/event-recoveries/outbox/{id}` 仅将指定 DEAD_LETTER Outbox CAS 回 `PENDING`。
- `POST /api/operation/event-recoveries/consumes/{id}` 读取持久化消息载荷，通过 `CoreEventDispatchService` 再次调用原领域命令。

- [x] **Step 1: 写失败测试**：非死信不可重放；重放写审计；消费重放调用真实 dispatch 边界且失败仍回到可追踪状态。
- [x] **Step 2: 运行红灯**：`mvn -pl mall-common,mall-operation-support -am test -DfailIfNoTests=false`。
- [x] **Step 3: 最小实现**：消费记录持久化 payload；恢复服务只改事件基础设施状态并调用 dispatch；审计记录操作人、原因、事件键和结果。
- [x] **Step 4: 运行绿灯**：重复 Step 2。

### Task 4: 配置、迁移与总体验证

**Files:**
- Modify: `deploy/docker-compose.yml`
- Modify: `deploy/.env.example`
- Modify: `deploy/scripts/preflight.sh`
- Modify: `mall-trade/src/main/resources/application.yml`
- Modify: `mall-user-app/src/main/resources/application.yml`
- Modify: `mall-operation-support/src/main/resources/application.yml`
- Modify: `mall-settlement/src/main/resources/application.yml`
- Modify: `docs/上线阻断项-写入口清单.md`
- Modify: `.superpowers/sdd/2026-08-29-online-blockers-remaining/progress.md`

- [x] **Step 1: 配置调用方独立密钥**：公共环境删除共享密钥，仅向 user-app、operation-support 注入自身签名密钥，向 Trade/settlement 注入允许调用方的验证密钥。
- [x] **Step 2: 增强 preflight**：生产部署缺少任一独立密钥、Redis 连接或迁移字段时失败。
- [x] **Step 3: 质量门禁**：依次执行 `mvn compile`、`mvn test -DfailIfNoTests=false`、`npm install` 和五端 build。
- [x] **Step 4: 浏览器验收**：启动可用的本地前端/后端，在内置沙箱浏览器检查五端无白屏、404、控制台红错；缺少 MySQL/Redis/RocketMQ 时明确保留生产验收阻断。
- [x] **Step 5: 静态检查**：执行 `git diff --check`，复核没有把暂缓功能入口重新引入。

**2026-08-30 复审整改记录：** 最终复审新增的 3 项代码阻断已进入验证：Compose 公共 `env_file` 已移除并增加容器密钥作用域契约；`evt_consume_record` 已增加 owner/到期租约，过期 `PROCESSING` 可原子重领且未过期投递不会 ACK；内部请求拒绝任何未来时间戳，关闭 nonce TTL 尾部重放窗口。专项测试已通过，最终全量门禁结果以本轮最新验证记录为准。当前环境缺少 MySQL 8、Redis、RocketMQ、Nacos、Docker 和真实支付渠道，生产迁移、中间件链路与真实支付 E2E 仍为上线阻断。

**2026-08-30 最终代码级验证记录：** `mvn compile` 26/26 模块成功；`mvn test -DfailIfNoTests=false` 26/26 模块成功，Surefire XML 汇总 570 个测试、0 失败、0 错误、0 跳过；权限契约 8/8、部署专项 preflight、`git diff --check` 和五端生产构建通过。内置沙箱浏览器访问 `127.0.0.1:5273` 至 `5277` 均为 HTTP 200、非白屏、无破图且控制台无 error。验收时发现角色工作台生产包预填测试账号/密码，已删除测试凭据、测试手机号和未落地的找回密码入口/路由/API，重建并复验输入框为空。用户 H5 在后端未启动时可展示明确加载失败态，但真实登录和业务写链路未完成环境级验证。`npm audit --omit=dev` 仍报告 20 个生产依赖风险（9 high、2 moderate、9 low），主要位于 uni-app 工具链且自动修复涉及大版本变更，必须单独升级回归后才能解除依赖安全阻断。

**2026-08-30 浏览器补充复验：** 仓配 H5 登录页仍存在仅弹出“请联系仓库主管重置密码”的假找回密码动作，已按一期上线基线隐藏入口并删除处理函数；权限契约扩展为同时约束角色工作台和仓配 H5，红灯 7/8、修复后 8/8，仓配生产构建及沙箱重载复验通过。

## Self-Review

- Spec coverage：占用持久状态、审批/退款门禁、成功/失败回执、死信重放、独立密钥、Body 摘要和集群 nonce 均有对应任务。
- Placeholder scan：无 TBD/TODO；每项均给出目标接口、文件和验证命令。
- Type consistency：回执状态字段和 `recordReservationReceipt` 在用户写入、售后服务和 operation-support 调用处一致；内部签名统一传 `bodySha256`。

## 反例

⚠️ 只把租期从 15 分钟延长到 24 小时仍不能闭环：MQ 故障超过租期后问题原样发生。另一个错误做法是回执失败时仍允许审核，随后依靠退款成功事件“补账”；这会先移动真实资金，再把数量冲突推入死信，违反资金安全红线。
