# 商城 Sandbox 模拟渠道整改实施计划

> 已由用户在 2026-09-02 明确批准。目标是交付隔离的 Sandbox 假微信登录、假支付与假退款闭环；生产环境保持真实微信渠道且未验收前关闭写入口。

## 全局约束

- 使用 `test`、`sandbox`、`prod` 三套互斥环境语义。
- Sandbox 不得接受客户端传入任意用户、OpenID、金额、渠道流水或支付状态。
- Sandbox 支付与退款必须复用正式支付域状态机、流水、Outbox 和下游消费者。
- 生产环境不得注册 test/sandbox 控制路由。
- 新功能和修复采用测试先行；不修改无关代码，不覆盖现有未提交改动。

## Task 1：Sandbox 假微信登录和会话隔离

- 增加仅 `sandbox` profile 注册的微信登录实现，通过服务端白名单 alias 映射预置 C 端用户。
- 复用 `usr_wechat_identity`，使用 `sandbox-mini-app` 和 `sandbox:{accountNo}` 身份。
- 调整禁用实现 Profile，保证环境中只有一个实现。
- Token 增加环境声明，Sandbox 与 prod 使用独立 issuer、密钥及会话前缀。
- 禁止 `prod+sandbox` 同时启用；登录编解码和会话撤销依赖改为必需，登出失败不得伪成功。
- 先补白名单、伪造身份、Profile 冲突、登出撤销和跨环境 Token 测试，再实现。

## Task 2：Sandbox 假支付与假退款

- 增加 Sandbox 支付网关，支付单仍由正式订单支付接口创建。
- 增加登录保护的 `POST /api/user/orders/{orderId}/payments/{payNo}/sandbox-confirm`，请求只含幂等键。
- 从数据库校验用户、订单、支付单及金额，渠道类型固定为 Sandbox，流水号为 `SBX-{payNo}`。
- 复用验证回调状态机和 `PAYMENT_SUCCESS` Outbox，重复确认返回首次结果。
- Sandbox 退款复用 `REFUND_REQUESTED`、退款状态机与 `REFUND_SUCCESS`，不直接修改售后或佣金。
- prod 环境下 test/sandbox 旧路由全部为 404。
- 先补归属、幂等、金额不可伪造、Profile 路由和退款状态机测试，再实现。

## Task 3：用户端 Sandbox 登录和支付交互

- `VITE_CHANNEL_MODE=sandbox` 时登录页使用受控账号 alias，不调用 `uni.login`，并常驻显示模拟环境标识。
- 支付页 Sandbox 模式显示“不真实扣款”确认，调用 sandbox-confirm 后重新查询支付单和订单；prod 继续调用 `uni.requestPayment`。
- 删除未使用的旧 `createPaymentTrade` 前端 API 和对应公开旧支付调用面。
- 先补前端契约测试，再修改页面并完成 user-h5 H5/小程序构建及浏览器验证。

## Task 4：旧核销隔离和安全契约

- 将 `/api/station/workbench/order-items/{id}/pickup-confirm` 拆至 `test` profile 或删除。
- Sandbox/prod 仅保留带配送站、批次、主体、权限和持久化幂等校验的新核销路由。
- 增加 prod/sandbox 聚合上下文测试、旧支付路由 404、Relay HMAC 篡改/过期/重放、跨主体数据范围测试。

## Task 5：E2E、功能冻结和发布配置

- 删除 Playwright 对关键步骤的可选元素弱断言；关键入口不存在必须失败。
- 建立 Sandbox 登录、加购、下单、支付、履约、核销、完成、分账及退款的可重复 E2E 数据契约。
- 清理“待接接口”可点击假操作；没有真实能力的入口隐藏或标记只读。
- 核心状态映射继续收敛到共享契约；提现保持 `payoutEnabled=false`。
- 增加 Sandbox 独立 MySQL/Redis/RocketMQ/Nacos/MinIO/CORS 配置与 preflight 隔离检查。

## Task 6：全量验证和 RC 收敛

- 依次运行 Maven compile/test、npm audit、五端构建和微信小程序构建。
- 使用内置沙箱浏览器验证改动页面和接口，无白屏、404、控制台红错和假成功。
- 对完整变更做代码审查，修复 Critical/Important 问题。
- 输出 RC 变更清单、配置快照、迁移 checksum 和回滚点；只提交明确属于本轮及此前已核验整改的文件，不吞并无法归属的用户改动。
