# Task 1 执行报告：上线状态基线和写入口清单

## 状态

已完成。建立了 45 条 Controller 非 GET 写路由的唯一契约清单，并将真实写入、只读、暂缓的页面与网关边界固化到状态矩阵和网关功能清单。

## TDD 证据

1. RED：清单尚不存在时运行 `mvn -pl mall-api -Dtest=ApiContractInventoryTest test`，测试按预期失败：`写入口清单不存在`。
2. GREEN：补齐清单和边界文档后，同一命令通过：`Tests run: 1, Failures: 0, Errors: 0`。

## 变更范围

- `mall-api/src/test/java/com/mall/api/contract/ApiContractInventoryTest.java`：扫描 `mall-*/src/main/java/**/controller/*Controller.java` 的 POST/PUT/PATCH/DELETE 映射，校验清单存在、路由唯一、权限/归属/状态/幂等字段齐全。
- `mall-api/pom.xml`：增加测试作用域 `spring-boot-starter-test`，仅用于契约测试。
- `docs/上线阻断项-写入口清单.md`：登记 45 条写路由及状态转移、权限码、幂等键。
- `docs/核心闭环功能状态矩阵.md`、`docs/功能清单-网关.md`：固化真实写入/只读/暂缓边界和上线门禁。

## 风险

- 清单验证的是路由登记完整性，不替代运行时鉴权、状态机和数据库幂等实现；P0 写动作仍需 QA 做接口和链路回归。
- 部分既有 Controller 尚未声明 `@PreAuthorize`，清单中的权限码属于必须补齐/核对的上线契约，不能视为已完成授权。
- 未纳入 GET 查询路由的响应结构校验，也未验证网关运行时下游服务是否可用。
