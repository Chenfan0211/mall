## ADDED Requirements

### Requirement: 仓库后台布局骨架
系统 SHALL 将仓库后台（web/wms-admin）布局迁移到 B1 设计规范：深墨蓝侧边栏 + 顶栏 + 面包屑 + 主内容区，与运营后台视觉一致但保留 WMS 菜单结构。

#### Scenario: WMS 布局渲染
- **WHEN** 仓库主管登录进入任意 WMS 页面
- **THEN** 展示 B1 风格的侧边栏（基础数据/采购入库上架/波次出库/配送回仓/库存流水/主管工作台分组）、顶栏与面包屑

#### Scenario: 视觉 Token 复用
- **WHEN** WMS 页面渲染卡片、表格、标签、按钮
- **THEN** 复用 `design-system-b1` 的 Token 与通用组件，与运营后台观感统一

### Requirement: WMS 菜单与权限
系统 SHALL 按仓库角色（主管/收货员/拣货员/装车员/司机）渲染可见菜单与操作按钮。

#### Scenario: 角色可见范围
- **WHEN** 非主管角色登录
- **THEN** 仅展示其职责范围内的菜单与动作按钮，越权页面/按钮不可见不可用
