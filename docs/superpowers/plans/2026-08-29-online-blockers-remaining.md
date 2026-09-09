# 上线阻断项剩余整改实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在已有代码级整改基础上，完成支付验签、WMS 出库复检、按数量佣金扣回、MQ 运行化和真实环境验收门禁。

**Architecture:** 保留现有模块边界和 ADR-002 聚合服务。支付、WMS、财务分别维护领域状态机；跨域联动只通过领域命令和 Outbox/MQ，不直接访问其他模块表。所有写命令必须状态校验、权限校验、数据范围校验、幂等和审计。

**Tech Stack:** Java 18、Spring Boot 3、MyBatis Plus、MySQL 8、Redis/Redisson、RocketMQ、Nacos、Vue3/Vite、uni-app、Docker Compose。

**Spec:** `docs/核心闭环功能状态矩阵.md`、`docs/上线阻断项-写入口清单.md`、`AGENTS.md`。

## Global Constraints

- 库存唯一写入口位于 `mall-wms`；不得人工 SQL 修改订单、库存、资金状态。
- 所有 DDL 只追加到 `Sql/mall.sql`，并同步 `Sql/changelog.md`。
- 模拟支付仅允许测试 profile；生产回调必须验签。
- 异常中心只能调用原领域重试命令，不能直接写业务表。
- 首期灰度限定一个城市、一个仓库和测试支付渠道。

## Tasks

### Task 1: 支付、退款和打款渠道安全

补齐 `PaymentChannelVerifier`、回调时间戳/nonce/signature 校验、生产强制验签配置；抽象退款和提现渠道流水及失败原因；补重复回调、金额篡改、签名失败、渠道超时测试。

### Task 2: WMS 出库复检与配送批次绑定

新增 `wms_outbound_recheck` 表、实体、Mapper、Service 和 `POST /api/wms/outbound/rechecks/{id}/complete`；装车前强制全部复检完成；站点到货和核销绑定 `deliveryStationId`；核销幂等键持久化并补状态前置测试。

### Task 3: 按退款数量扣回佣金

给 `fin_commission_detail` 增加已扣回金额/数量和最近幂等键；退款事件携带 `refundQty/refundAmount/refundNo/orderItemId`；扣回按商品行佣金单价计算并限制累计金额；补部分退款和重复消费测试。

### Task 4: Outbox/MQ 运行化

启用 RocketMQ Producer/Consumer、定时发布、3 次重试、死信和监控指标；保证八类核心事件事务内写 Outbox、消费按 `bizKey+eventType+version` 幂等；补隔离库迁移和 MQ 连通性检查。

### Task 5: 部署门禁和全链路验收

统一 Compose/Nacos/网关服务清单，增强 preflight 检查；补权限契约、五端 smoke 和核心 E2E；执行单城市单仓库灰度演练、Outbox 重放和应用回滚演练。

## Acceptance

- 支付回调必须验签，重复回调不重复记账。
- 未复检不能装车，其他配送批次不能核销当前订单。
- 部分退款只扣对应商品行和数量的佣金。
- MQ 不可用时 Outbox 保留并重试，三次失败进入死信。
- 所有构建、测试、E2E、部署 preflight 和回滚演练通过后才解除上线阻断。
