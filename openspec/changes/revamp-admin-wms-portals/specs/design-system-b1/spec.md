## ADDED Requirements

### Requirement: 统一设计 Token
系统 SHALL 在两个后台提供统一的设计 Token（色板、尺寸、圆角、阴影、字体），以 `design/design-system-B1.md` 为基准，落地为各前端 `src/styles/tokens.scss`。

#### Scenario: 主色与语义色一致
- **WHEN** 任一后台渲染按钮、链接、标签、图表
- **THEN** 主色取 `--pri: #3a56a8`，成功/警告/危险/信息严格映射 `--ok/--warn/--danger/--info`，不得使用规范外的硬编码颜色

#### Scenario: Element Plus 主题对齐
- **WHEN** 页面使用 Element Plus 组件
- **THEN** `--el-color-primary`、圆角、表头背景、hover 底色等派生自本 Token，视觉与规范一致

### Requirement: 通用组件库
系统 SHALL 抽取跨后台复用的通用组件：KPI 指标卡（左色条形态 A / 曲线形态 B）、状态标签、进度条水位、筛选区、空态、加载态、图表封装。

#### Scenario: KPI 卡两种形态可用
- **WHEN** 页面需要展示关键指标
- **THEN** 可选用形态 A（左色条 + 淡化大角标，语义色数值）或形态 B（图标底 + 迷你 SVG 曲线），圆角与阴影遵循规范

#### Scenario: 空态与加载态统一
- **WHEN** 列表无数据或数据加载中
- **THEN** 展示统一空态（线性图标 + 说明 + 可选操作）或骨架屏，禁止整页白屏

### Requirement: 图标与图表规范
系统 SHALL 使用统一线性描边 SVG 图标，禁止 emoji/符号字充当图标；图表使用统一语义色与轻量实现。

#### Scenario: 图标风格统一
- **WHEN** 渲染导航、按钮、卡片、行内图标
- **THEN** 全部为 `viewBox 0 0 24 24`、`stroke-width 1.7`、`fill none` 的线性图标，来自同一图标集

#### Scenario: 禁用重型可视化
- **WHEN** 页面需要图表
- **THEN** 仅使用固定折线/面积/柱/甘特等轻量图表，不引入自定义 BI/大屏
