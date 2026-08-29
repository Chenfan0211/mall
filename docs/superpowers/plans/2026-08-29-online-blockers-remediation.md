# 社区团购 + WMS 上线阻断项整改实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在不破坏现有模块边界的前提下，完成交易、仓配、售后、资金和发布配置的可追溯闭环，使核心链路满足上线验收门槛。

**Architecture:** 保留现有 Maven 业务模块和 ADR-002 聚合运行时。库存、订单、支付、售后、WMS、资金各自维护状态机和写入口，通过 `mall-api` 事件契约与 Outbox 连接；异常中心只能调用原领域重试命令。所有高风险写操作采用业务唯一键幂等、条件更新、操作日志和状态回刷。

**Tech Stack:** Java 18、Spring Boot 3、MyBatis Plus、MySQL 8、Redis/Redisson、RocketMQ、Nacos、Vue3/Vite/TypeScript、uni-app、Docker Compose。

**Spec:** `docs/核心闭环功能状态矩阵.md`、`docs/ADR-002-运行时服务合并.md`、`AGENTS.md` 中的核心流程与上线验收标准。

## Global Constraints

- 库存唯一写入口必须位于 `mall-wms` 或统一库存领域服务，禁止用户端和交易服务直接改库存表。
- 所有 DDL 只能追加到 `Sql/mall.sql`，并同步 `Sql/changelog.md`。
- 所有高风险动作必须校验状态、权限、数据范围、幂等键，并写操作日志和业务流水。
- 异常中心不能直接修改订单、库存或资金，只能创建待办和调用原领域重试命令。
- 默认运行时采用 ADR-002 的 10 个聚合服务，旧模块只允许通过 legacy profile 启动。
- 每个任务必须先写失败测试，再写最小实现；完成前执行 `mvn compile`、`mvn test`、受影响前端构建和沙箱浏览器验收。
- 暂缓功能不新增入口、路由、接口和权限。

## 上线门槛与依赖顺序

整改按以下依赖推进：

```text
状态/权限/幂等契约冻结
        ↓
库存领域 + 订单支付状态
        ↓
WMS 收货到核销 + 售后退款
        ↓
Outbox/MQ 可靠投递 + 佣金/分账
        ↓
聚合部署、前端路由、五端验收、灰度发布
```

任何一层未通过验收，不得进入下一层的生产演练。

### Task 1: 建立上线状态基线和写入口清单

**Files:**
- Modify: `docs/核心闭环功能状态矩阵.md`
- Create: `docs/上线阻断项-写入口清单.md`
- Modify: `docs/功能清单-网关.md`
- Test: `mall-api/src/test/java/com/mall/api/contract/ApiContractInventoryTest.java`

**Interfaces:**
- Produces: 每个业务动作对应的 `HTTP method + URL + permission + owner module + state transition + idempotent key` 清单。
- Consumes: 当前 Controller 路由、前端 API 调用、`Sql/mall.sql` 状态字典。

- [ ] **Step 1: 写契约测试**：扫描各模块 Controller 映射，断言核心写动作不能只有查询路由，并断言每个写路由存在权限码和幂等字段说明。
- [ ] **Step 2: 运行测试确认失败**：运行 `mvn -pl mall-api -Dtest=ApiContractInventoryTest test`，新清单未建立时应失败并列出缺失动作。
- [ ] **Step 3: 固化清单**：将当前动作标记为“真实写入/只读/暂缓”，移除页面中“点击后仅提示”的入口，不能把未实现动作伪装成成功。
- [ ] **Step 4: 运行测试确认通过**：运行 `mvn -pl mall-api -Dtest=ApiContractInventoryTest test`，确认核心动作均有唯一写入口。
- [ ] **Step 5: 提交**：`git add docs/ docs/功能清单-网关.md mall-api/src/test`，提交 `docs: freeze online write-entry matrix`。

### Task 2: 迁移库存锁定到 WMS 领域服务

**Files:**
- Modify: `mall-api/src/main/java/com/mall/api/wms/vo/WmsCommandVO.java`
- Create: `mall-api/src/main/java/com/mall/api/wms/vo/InventoryLockCommandVO.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/service/WmsInventoryService.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/service/impl/WmsInventoryServiceImpl.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/mapper/WmsInventoryMapper.java`
- Modify: `mall-wms/src/main/resources/mapper/WmsInventoryMapper.xml`
- Modify: `mall-user/src/main/java/com/mall/user/service/impl/UserOrderServiceImpl.java`
- Modify: `mall-user/src/main/java/com/mall/user/mapper/SalePublishSkuMapper.java`
- Test: `mall-wms/src/test/java/com/mall/wms/service/impl/WmsInventoryServiceImplTest.java`
- Test: `mall-user/src/test/java/com/mall/user/service/impl/UserOrderServiceImplTest.java`

**Interfaces:**
- Produces: `InventoryLockResult lock(String bizNo, List<InventoryLockCommandVO> items)`、`void release(String bizNo)`、`void confirmSold(String bizNo)`。
- Consumes: `wms_inventory`、`wms_inventory_lock`、订单 `ord_order.idempotent_key`。

- [ ] **Step 1: 写并发失败测试**：库存为 1 时并发执行两个 `lock`，断言只有一个成功；重复 `lock`、重复 `release`、重复 `confirmSold` 均不重复改数量。
- [ ] **Step 2: 运行测试确认失败**：运行 `mvn -pl mall-wms -Dtest=WmsInventoryServiceImplTest test`，确认当前 `sale_publish_sku.locked_qty` 路径无法满足测试。
- [ ] **Step 3: 实现条件更新**：使用 `UPDATE ... WHERE available_qty >= ?` 或 Redis 原子脚本；写 `wms_inventory_lock` 和 `wms_inventory_log`，保证 `plannedStockQty >= soldQty + lockedQty`。
- [ ] **Step 4: 接入下单链路**：`UserOrderServiceImpl` 只调用库存领域接口；锁定失败时订单事务回滚，取消、超时、支付失败调用 `release`，支付成功调用 `confirmSold`。
- [ ] **Step 5: 运行通过测试**：运行 `mvn -pl mall-wms,mall-user -am test`，补充库存为 0、重复幂等和订单回滚断言。
- [ ] **Step 6: 提交**：提交 `feat(wms): move order inventory locks to inventory domain`。

### Task 3: 打通支付回调、取消和超时释放

**Files:**
- Modify: `mall-api/src/main/java/com/mall/api/payment/vo/PaymentCallbackVO.java`
- Create: `mall-api/src/main/java/com/mall/api/payment/event/PaymentSuccessEvent.java`
- Modify: `mall-payment/src/main/java/com/mall/payment/service/impl/PaymentCommandServiceImpl.java`
- Modify: `mall-payment/src/main/java/com/mall/payment/controller/PaymentTradeController.java`
- Modify: `mall-trade/src/main/java/com/mall/trade/service/OrderCommandService.java`
- Create: `mall-trade/src/main/java/com/mall/trade/service/impl/OrderCommandServiceImpl.java`
- Modify: `mall-job/src/main/java/com/mall/job/service/impl/MallScheduledJobServiceImpl.java`
- Modify: `mall-job/src/main/resources/mapper/MallJobBizMapper.xml`
- Test: `mall-payment/src/test/java/com/mall/payment/service/impl/PaymentCommandServiceImplTest.java`
- Test: `mall-trade/src/test/java/com/mall/trade/service/impl/OrderCommandServiceImplTest.java`

**Interfaces:**
- Produces: `PaymentCommandService.handleCallback()` 发布带 `payNo/orderNo/msgId/traceId` 的支付成功事件；`OrderCommandService.markPaid(orderNo, payNo, idempotentKey)`。
- Consumes: 支付单终态、订单待付款状态、库存 `release/confirmSold` 命令。

- [ ] **Step 1: 写失败测试**：重复成功回调只允许一次订单状态变更和一次支付流水；支付超时只取消待付款订单并释放库存锁；已取消订单收到成功回调进入人工异常而不改状态。
- [ ] **Step 2: 运行测试确认失败**：分别运行支付和交易模块测试，确认回调目前只更新支付单。
- [ ] **Step 3: 实现订单命令和事件消费**：支付成功通过内部事件/聚合服务调用交易命令，交易命令使用条件更新 `trade_status=10 AND pay_status=10`，成功后再确认库存销售。
- [ ] **Step 4: 实现主动取消**：新增 `POST /api/payment/trades/{payNo}/cancel`，只允许待支付/处理中状态；渠道取消失败保留处理中并进入重试任务。
- [ ] **Step 5: 接入超时任务**：超时任务按 `expire_time` 批量幂等取消，释放所有订单锁，并记录失败原因。
- [ ] **Step 6: 运行通过测试并提交**：`mvn -pl mall-payment,mall-trade,mall-job -am test`，提交 `feat(payment): connect payment terminal states to orders`。

### Task 4: 实现售后退款联动和佣金扣回

**Files:**
- Modify: `mall-api/src/main/java/com/mall/api/aftersale/vo/AfterSaleAuditVO.java`
- Create: `mall-api/src/main/java/com/mall/api/aftersale/vo/RefundRetryVO.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/service/AfterSaleCommandService.java`
- Modify: `mall-aftersale/src/main/java/com/mall/aftersale/service/impl/AfterSaleCommandServiceImpl.java`
- Modify: `mall-payment/src/main/java/com/mall/payment/service/impl/PaymentCommandServiceImpl.java`
- Modify: `mall-finance/src/main/java/com/mall/finance/service/impl/CommissionServiceImpl.java`
- Modify: `mall-operation-support/src/main/java/com/mall/operation/controller/ExceptionController.java`
- Test: `mall-aftersale/src/test/java/com/mall/aftersale/service/impl/AfterSaleCommandServiceImplTest.java`
- Test: `mall-payment/src/test/java/com/mall/payment/service/impl/PaymentCommandServiceImplTest.java`
- Test: `mall-finance/src/test/java/com/mall/finance/service/impl/CommissionServiceImplTest.java`

**Interfaces:**
- Produces: `POST /api/aftersale/after-sales/{id}/refund`、`POST /api/aftersale/after-sales/{id}/refund/retry`；退款成功事件只触发一次佣金扣回。
- Consumes: 售后商品行数量、支付单可退款金额、佣金明细状态。

- [ ] **Step 1: 写失败测试**：退款金额超过剩余可退金额必须拒绝；部分商品行退款只扣对应佣金；重复退款回调不重复扣佣金；退款失败可通过原退款服务重试。
- [ ] **Step 2: 运行测试确认失败**：运行三个模块的目标测试，记录当前售后主单不随退款状态变化的失败。
- [ ] **Step 3: 实现售后状态机**：`WAIT_AUDIT -> APPROVED -> WAIT_REFUND -> REFUND_PROCESSING -> REFUND_SUCCESS`，驳回、撤销、失败、超时关闭均保留原因和责任人。
- [ ] **Step 4: 实现佣金扣回**：按订单商品行和退款数量计算扣回金额，使用佣金明细业务唯一键幂等；账户余额不足时进入异常，不允许负余额。
- [ ] **Step 5: 限制异常中心**：异常中心只能展示失败原因并调用 `refund/retry`，禁止直接改售后、订单、支付或资金表。
- [ ] **Step 6: 通过测试并提交**：`mvn -pl mall-aftersale,mall-payment,mall-finance,mall-operation-support -am test`，提交 `feat(aftersale): close refund and commission loop`。

### Task 5: 补齐 WMS 收货、质检、上架、到货、核销和回仓

**Files:**
- Modify: `mall-api/src/main/java/com/mall/api/wms/vo/WmsCommandVO.java`
- Create: `mall-api/src/main/java/com/mall/api/wms/vo/InboundReceiveVO.java`
- Create: `mall-api/src/main/java/com/mall/api/wms/vo/PutawayConfirmVO.java`
- Create: `mall-api/src/main/java/com/mall/api/wms/vo/PickupVerifyVO.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/service/WmsInboundService.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/service/impl/WmsInboundServiceImpl.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/service/impl/WmsBaseServiceImpl.java`
- Modify: `mall-wms/src/main/java/com/mall/wms/controller/WmsCommandController.java`
- Modify: `mall-station/src/main/java/com/mall/station/service/impl/StationOrderServiceImpl.java`
- Modify: `mall-user/src/main/java/com/mall/user/service/impl/UserOrderServiceImpl.java`
- Test: `mall-wms/src/test/java/com/mall/wms/service/impl/WmsInboundServiceImplTest.java`
- Test: `mall-wms/src/test/java/com/mall/wms/controller/WmsCommandControllerTest.java`
- Test: `mall-station/src/test/java/com/mall/station/service/impl/StationOrderServiceImplTest.java`

**Interfaces:**
- Produces: `POST /api/wms/inbounds/{id}/receive`、`POST /api/wms/putaways/{id}/confirm`、`POST /api/station/orders/{orderId}/items/{itemId}/pickup`、`POST /api/wms/returns/{id}/handover`。
- Consumes: 仓库/库区/操作人数据权限、WMS 状态枚举、订单商品行履约状态。

- [ ] **Step 1: 写状态前置测试**：未收货不能质检，未质检不能上架，未出库不能司机签到，未到货不能用户核销；重复命令返回原结果。
- [ ] **Step 2: 运行测试确认失败**：运行 WMS 和站点目标测试，确认收货、核销、回仓写接口缺失或只读。
- [ ] **Step 3: 实现收货与上架**：按实收数量写 `wms_receive_record`、质量凭证、上架任务、库存流水；差异数量生成供应商异常待办。
- [ ] **Step 4: 实现站点到货和商品行核销**：到货确认更新配送站状态；核销只允许对应用户、站点、商品行处于待自提，核销后调用订单商品行完成命令。
- [ ] **Step 5: 实现回仓交接**：司机/站点/仓库权限校验，回仓数量不能超过未交接数量，写回仓流水并恢复可售或报损状态。
- [ ] **Step 6: 通过测试并提交**：`mvn -pl mall-wms,mall-station,mall-user -am test`，提交 `feat(wms): complete inbound pickup and return commands`。

### Task 6: 建立 Outbox、RocketMQ 事件和死信重试

**Files:**
- Modify: `mall-api/src/main/java/com/mall/api/event/EventEnvelope.java`
- Create: `mall-common/src/main/java/com/mall/common/event/OutboxEvent.java`
- Create: `mall-common/src/main/java/com/mall/common/event/OutboxEventMapper.java`
- Create: `mall-common/src/main/java/com/mall/common/event/OutboxPublisher.java`
- Modify: `pom.xml`
- Modify: `mall-operation-support/pom.xml`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/MallEventProducer.java`
- Create: `mall-operation-support/src/main/java/com/mall/operation/mq/MallEventConsumer.java`
- Modify: `Sql/mall.sql`
- Modify: `Sql/changelog.md`
- Test: `mall-common/src/test/java/com/mall/common/event/OutboxPublisherTest.java`
- Test: `mall-operation-support/src/test/java/com/mall/operation/mq/MallEventConsumerTest.java`

**Interfaces:**
- Produces: `EventEnvelope(msgId, traceId, bizKey, eventType, eventVersion, occurredAt, payload)`；消费失败重试 3 次后进入死信记录。
- Consumes: 订单创建、支付成功、支付超时取消、截团、出库完成、售后审核通过、退款成功、订单完成。

- [ ] **Step 1: 写失败测试**：数据库事务成功但发送失败时 Outbox 必须保留；相同 `bizKey` 消费两次只能执行一次业务动作；连续失败三次进入死信。
- [ ] **Step 2: 运行测试确认失败**：运行 `mvn -pl mall-common,mall-operation-support -am test`，确认当前无事件基础设施。
- [ ] **Step 3: 追加 Outbox 表**：在 `Sql/mall.sql` 追加 `evt_outbox` 和 `evt_consume_record`，字段包含业务键、事件版本、状态、重试次数、下次重试时间、错误原因、审计时间。
- [ ] **Step 4: 实现发布和消费**：业务事务内写 Outbox；定时发布器投递 RocketMQ；消费者先写消费幂等记录，再调用原领域命令。
- [ ] **Step 5: 接入八类核心事件**：每个事件定义 Topic、消费者组和 payload，禁止消费者直接操作其他领域 Mapper。
- [ ] **Step 6: 通过测试并提交**：运行 Outbox、消费者、事务回滚测试，提交 `feat(event): add outbox and reliable mq delivery`。

### Task 7: 统一 Token、权限和数据范围

**Files:**
- Modify: `mall-auth/src/main/java/com/mall/auth/service/impl/AuthServiceImpl.java`
- Modify: `mall-auth/src/main/java/com/mall/auth/controller/AuthController.java`
- Modify: `mall-common/src/main/java/com/mall/common/security/MallDataPermissionHandler.java`
- Modify: `mall-system/src/main/java/com/mall/system/service/impl/PermissionServiceImpl.java`
- Modify: `Sql/mall.sql`
- Modify: `web/admin/src/store/session.ts`
- Modify: `web/wms-admin/src/store/session.ts`
- Modify: `web/user-h5/src/stores/userState.ts`
- Modify: `web/*/src/utils/request.ts`
- Test: `mall-auth/src/test/java/com/mall/auth/service/impl/AuthServiceImplTest.java`
- Test: `mall-common/src/test/java/com/mall/common/security/MallDataPermissionHandlerTest.java`
- Test: `mall-system/src/test/java/com/mall/system/service/PermissionContractTest.java`

**Interfaces:**
- Produces: access token 与 refresh token 使用不同签名/过期配置；刷新接口轮换 refresh token；权限统一为 `module:resource:action`。
- Consumes: Token 主体中的角色、主体类型、主体 ID、城市/仓库/库区数据范围。

- [ ] **Step 1: 写失败测试**：refresh token 不能被 access token 接口接受；旧 refresh token 轮换后不能再次使用；供应商、司机、仓库角色越权查询必须拒绝。
- [ ] **Step 2: 运行测试确认失败**：运行 auth/system/common 目标测试，确认当前两类 Token 编解码体系未独立。
- [ ] **Step 3: 实现独立 Token 配置和轮换**：保存 refresh token 哈希及版本；刷新成功作废旧 token，失败清理会话；前端 401 只允许单飞刷新。
- [ ] **Step 4: 统一权限映射**：清理 `module:resource:view` 与旧权限别名，SQL 菜单、后端 `@PreAuthorize`、前端 `v-perm` 使用同一命名表。
- [ ] **Step 5: 通过权限契约测试并提交**：提交 `feat(auth): separate token lifecycle and permission contracts`。

### Task 8: 完成聚合部署、API 地址和前端质量门禁

**Files:**
- Modify: `deploy/docker-compose.yml`
- Modify: `deploy/nginx/conf.d/mall.conf`
- Modify: `deploy/.env.example`
- Modify: `mall-gateway/src/main/resources/application.yml`
- Modify: `web/*/.env.example`
- Modify: `web/*/vite.config.*`
- Modify: `web/admin/src/router/index.ts`
- Modify: `web/wms-admin/src/router/index.ts`
- Test: `deploy/scripts/verify-deploy.sh`
- Test: `deploy/scripts/preflight.sh`
- Test: `web/tests/smoke/*.spec.ts`

**Interfaces:**
- Produces: 单一服务清单、统一相对 API `/api`、五端构建命令、桌面/移动端 smoke 测试。
- Consumes: ADR-002 服务拓扑、网关路由、Nacos dataId、前端 `VITE_API_BASE_URL`。

- [ ] **Step 1: 写发布前失败检查**：脚本发现重复端口、缺少网关路由、硬编码内网 IP、静态资源不存在时返回非零退出码。
- [ ] **Step 2: 运行检查确认失败**：运行 `deploy/scripts/preflight.sh` 和 `rg "192\\.168\\.28\\.242" web deploy`，记录剩余问题。
- [ ] **Step 3: 固化聚合拓扑**：Compose 默认只启动 ADR-002 服务，旧模块放入 legacy profile；网关、Nacos、Docker 服务名和端口保持一致。
- [ ] **Step 4: 修复前端路由和资源**：每个按钮要么有真实命令和状态回刷，要么移除入口；资源使用可打包路径，构建警告升级为资源缺失错误。
- [ ] **Step 5: 完成五端 smoke**：依次执行：
  `npm install`、`npm --prefix web run build:admin`、`build:wms-admin`、`build:user-h5`、`build:role-workbench-h5`、`build:warehouse-h5`；沙箱检查登录、订单、WMS、角色和提现页面无白屏、404、控制台红错。
- [ ] **Step 6: 提交**：提交 `chore(deploy): enforce aggregate topology and frontend quality gates`。

### Task 9: 全链路验收、灰度和回滚演练

**Files:**
- Create: `reports/上线前核心闭环验收-YYYYMMDD.md`
- Create: `docs/deploy/上线演练与回滚手册.md`
- Modify: `deploy/scripts/verify-deploy.sh`
- Test: `web/tests/e2e/core-loop.spec.ts`
- Test: `mall-user/src/test/java/com/mall/user/e2e/CoreOrderLoopTest.java`

**Interfaces:**
- Produces: 可重复执行的验收报告、灰度检查表、数据库和消息回滚步骤。
- Consumes: Tasks 2-8 的接口、测试数据和聚合服务。

- [ ] **Step 1: 执行交易并发验收**：库存为 1 并发下单只能成功一单；支付重复回调不重复记账；支付超时取消释放库存；多商品分批核销后才完成订单。
- [ ] **Step 2: 执行仓配前置验收**：未收货不能上架，未拣货不能复检，未复检不能装车，未出库不能发车，未到货不能核销。
- [ ] **Step 3: 执行资金验收**：退款不超过可退金额；退款成功才扣佣金；提现不能绕过审核；失败重试不重复扣款；所有动作可追溯到流水和日志。
- [ ] **Step 4: 执行权限验收**：供应商、站点、仓库、司机只能看到授权主体数据；菜单、按钮、后端权限三者一致。
- [ ] **Step 5: 灰度和回滚**：先以 1 个城市、1 个仓库和测试支付渠道灰度；保留旧读接口；若状态或资金不一致，停止写流量、重放 Outbox、回滚应用版本，不直接回写业务表。
- [ ] **Step 6: 发布结论**：验收报告全部通过才标记“核心闭环可上线”；任何一项失败都回到对应任务修复，不以页面成功提示代替数据库证据。

## 剩余明确风险

- 真实微信/支付渠道签名校验、退款渠道适配和提现打款渠道仍需外部联调，不能用模拟确认替代生产验收。
- 当前已有提现命令实现仍缺独立操作审计表和专用打款失败原因字段，Task 7/9 必须补齐证据链。
- 本地没有可用 MySQL 时只能完成单元/契约测试，不能宣称真实落库链路通过；上线前必须使用隔离验收库执行完整 E2E。
- 沙箱浏览器若加载到旧版路由壳，必须先修正启动入口或端口，再执行页面验收，不能把登录页无报错当作业务页通过。

## 反例与防错

⚠️ 反例：只在 `PaymentCommandServiceImpl` 中把支付单改成成功，然后前端提示“支付成功”，但交易订单和库存锁没有变化。该做法会产生资金已收、订单仍待付款、库存继续被占用的三方不一致。

⚠️ 反例：异常中心直接把退款失败订单改成已退款，或者直接把 WMS 库存加回。这样会绕过原领域状态机和流水，导致重复退款、负库存和无法对账。正确做法是异常中心记录原因并调用退款/WMS 原命令重试。
