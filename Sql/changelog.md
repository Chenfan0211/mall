| 日期 | 操作类型 | 涉及表 | 操作人 | 用途说明 |
|------|----------|--------|--------|----------|
| 2026-09-02 | 改表/兼容迁移 | fin_split_flow | codex | 增加 `retry_count`、`last_retry_key`；按字段执行 information_schema 条件检查和幂等 ALTER，兼容历史库重复执行。 |
| 2026-08-30 | 改表/索引 | evt_consume_record | codex | 增加消费租约 owner/到期时间和原子领取索引，允许崩溃后的 PROCESSING 记录过期重领，并防止旧消费者覆盖新结果。 |
| 2026-08-30 | 改表/回填/建表/权限 | evt_consume_record, evt_outbox, op_event_recovery_log, sys_role_button | codex | 消费记录持久化完整事件信封并回填可恢复历史载荷；新增 Outbox/消费死信恢复审计表和平台管理员精确恢复权限，缺失死信载荷时硬阻断发布。 |
| 2026-08-30 | 改表/回填/硬门禁 | afs_after_sale | codex | 增加售后数量占用确认状态、失败原因和确认时间；历史售后迁为已确认，新申请由应用写待确认，并以非法状态预检阻断发布。 |
| 2026-08-30 | 改表/迁移 | ord_order_item_aftersale_reservation | codex | Task 5 Fix Round 5：增加 15 分钟临时租约 expires_at、已确认(15)/已过期(40)状态及租约扫描索引；旧活动状态 10 在无租期时回填为已确认，并以异常状态硬门禁阻断发布。 |
| 2026-08-30 | 初始化 | sys_role_button | codex | 为平台管理员、财务、售后运营补齐提现审核/打款与售后审核通过/驳回的精确三段权限种子，保障真实写入口可达。 |
| 2026-06-24 | 建表 | sys_account, sys_account_subject, sys_role, sys_account_role, sys_menu, sys_role_menu, sys_role_button, sys_data_scope, sys_account_data_scope, sys_dict_type, sys_dict_item, sys_region, sys_city, sys_config, sys_task, sys_operation_log, sys_export_log, sys_login_log, sys_file_asset | codex | 建立后台、WMS、供应商、自提点、团长账号、权限、数据范围、字典、审计、导出、文件基础表 |
| 2026-06-24 | 建表 | usr_user, usr_pickup_person, usr_station, usr_leader, usr_station_leader, usr_station_leave, usr_user_favorite, usr_browse_history, usr_comment | codex | 建立C端用户、自提点、团长、休假、收藏、浏览历史和评价基础表 |
| 2026-06-24 | 建表 | prd_category, prd_product, prd_sku, prd_stock_spec, prd_sku_stock_spec, prd_rank_tag, sale_publish_period, sale_publish_sku, sale_publish_scope, sale_period_snapshot | codex | 建立商品基础资料、SKU、库存规格、榜单标签、团期发布和快照表 |
| 2026-06-24 | 建表 | ord_cart, ord_order, ord_order_item, ord_order_status_log, ord_fulfillment_track, ord_stockout_record, ord_replenish_order, pay_trade, pay_refund_trade, pay_fund_flow, afs_after_sale, afs_after_sale_item, afs_audit_log, afs_return_record | codex | 建立购物车、订单、订单商品履约、支付退款流水、售后审核与退货记录表 |
| 2026-06-24 | 建表 | sup_supplier, sup_supplier_contact, sup_qualification, sup_contract, pur_purchase_order, pur_purchase_item, pur_purchase_audit_log, pur_delivery_order, pur_delivery_item, pur_purchase_source_log | codex | 建立供应商主体、资质合同、采购单、采购审核和送货到仓表 |
| 2026-08-30 | 供应商采购到仓命令 | pur_purchase_audit_log, pur_delivery_order | codex | 新增供应商确认供货、缺货反馈、补充供货、创建送货单、到仓凭证和送货提交幂等键及状态联动 |
| 2026-06-24 | 建表 | wms_warehouse, wms_zone, wms_location, wms_line, wms_line_station, wms_driver, wms_inbound_order, wms_inbound_item, wms_receive_record, wms_quality_file, wms_putaway_task, wms_inventory, wms_inventory_lock, wms_inventory_log, wms_wave_batch, wms_pick_task, wms_pick_item, wms_loading_order, wms_loading_item, wms_outbound_order, wms_delivery_order, wms_delivery_station, wms_driver_sign_record, wms_return_handover, wms_stocktake_order, wms_operation_log | codex | 建立第一版WMS主链路，覆盖收货、上架、库存、波次、拣货、装车出库、司机配送、回仓确认和日志 |
| 2026-06-24 | 建表 | fin_account, fin_account_flow, fin_commission_detail, fin_split_flow, fin_withdraw_apply, fin_deposit_record, fin_supplier_settlement, fin_reconciliation_batch, op_todo, op_exception_record, msg_template, msg_record, rpt_snapshot, rpt_export_task, search_suggest_word | codex | 建立佣金账户、资金流水、分账提现、对账、待办异常、消息通知、固定报表和搜索联想词表 |
| 2026-06-24 | 初始化 | sys_dict_type, sys_dict_item, sys_role, sys_menu, sys_role_menu, sys_region, sys_city, wms_warehouse, wms_zone, sys_data_scope | codex | 初始化第一版角色、菜单、角色菜单授权、状态字典、大区城市、采购仓、库区和数据范围 |
| 2026-06-24 | 改表/初始化 | sys_account, sys_account_subject, sys_role, sys_menu, sys_role_menu, sys_dict_item | codex | 补充角色工作台账号主体绑定、自提点账号、团长账号、供应商工作台账号和菜单初始化 |
| 2026-06-24 | 初始化 | sys_account, sys_account_subject, sys_account_role, sys_account_data_scope, sys_role_button, sys_config, sys_task, sys_operation_log, sys_export_log, sys_login_log, sys_file_asset, sys_city, sup_supplier, sup_supplier_contact, sup_qualification, sup_contract, usr_user, usr_pickup_person, usr_station, usr_leader, usr_station_leader, usr_station_leave, prd_category, prd_product, prd_sku, prd_stock_spec, prd_sku_stock_spec, prd_rank_tag, sale_publish_period, sale_publish_sku, sale_publish_scope, sale_period_snapshot, ord_cart, ord_order, ord_order_item, ord_order_status_log, ord_fulfillment_track, ord_stockout_record, ord_replenish_order, pay_trade, pay_refund_trade, pay_fund_flow, afs_after_sale, afs_after_sale_item, afs_audit_log, afs_return_record, pur_purchase_order, pur_purchase_item, pur_purchase_audit_log, pur_delivery_order, pur_delivery_item, pur_purchase_source_log, wms_location, wms_line, wms_line_station, wms_driver, wms_inbound_order, wms_inbound_item, wms_receive_record, wms_quality_file, wms_putaway_task, wms_inventory, wms_inventory_lock, wms_inventory_log, wms_wave_batch, wms_pick_task, wms_pick_item, wms_loading_order, wms_loading_item, wms_outbound_order, wms_delivery_order, wms_delivery_station, wms_driver_sign_record, wms_return_handover, wms_stocktake_order, wms_operation_log, fin_account, fin_account_flow, fin_commission_detail, fin_split_flow, fin_withdraw_apply, fin_deposit_record, fin_supplier_settlement, fin_reconciliation_batch, op_todo, op_exception_record, msg_template, msg_record, rpt_snapshot, rpt_export_task, search_suggest_word | codex | 补充全模块页面状态测试数据，覆盖运营后台、仓库后台、仓配H5、角色工作台小程序的关键列表状态 |
| 2026-06-24 | 初始化 | sys_account | codex | 回填测试账号统一密码 Test@123456 的 BCrypt 哈希，支持 mall-auth 密码登录联调 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充运营待办与异常中心查看权限，支持 mall-operation 查询接口联调 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充商品中心、SKU、类目和团期查询权限，支持 mall-product、mall-sale 首批查询接口联调 |
| 2026-06-24 | 改表/初始化 | sys_role_button | codex | 修正商品与团期查询权限的供应商角色归属，移除误授予财务角色的商品权限，补齐供应商后台和供应商工作台权限 |
| 2026-06-24 | 初始化 | sys_account_data_scope, sys_role_button | codex | 补齐采购员测试账号的城市数据范围和商品团期查看权限，确保商品与团期页面可联调 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充订单中心、订单商品、履约跟踪和缺货记录只读权限，支持 mall-trade 查询接口联调 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充支付单、退款单和资金流水只读权限，支持 mall-payment 查询接口联调 |
| 2026-06-24 | 初始化 | sys_account_data_scope | codex | 补齐财务和售后测试账号的数据范围，确保支付退款读侧接口联调可见数据 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充售后单、售后商品、售后审核日志和退货记录只读权限，支持 mall-aftersale 查询接口联调 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充供应商档案、资质合同、采购单和送货单只读权限，支持 mall-supplier 查询接口联调 |
| 2026-06-24 | 初始化 | sys_role_button | codex | 补充财务账户、佣金分账、提现押金、供应商结算和对账只读权限，支持 mall-finance 查询接口联调 |
| 2026-06-25 | 初始化 | sys_role_button | codex | 补充WMS仓储履约只读权限，支持 mall-wms 查询接口联调 |
| 2026-06-25 | 初始化 | sys_role_button | codex | 补充角色工作台自提点/团长只读权限，支持 mall-station 查询接口联调 |
| 2026-06-25 | 初始化 | sys_role_button | codex | 补充角色工作台自提点/团长动作权限，支持核销、到货确认、休假、提现和消息已读接口联调 |
| 2026-06-25 | 初始化 | sys_dict_type, sys_dict_item | codex | 补充账户流水类型字典，区分财务驳回解冻和申请人主动撤回 |
| 2026-06-25 | 初始化 | sys_role_button | codex | 补充供应商工作台首页聚合权限，支持供应商小程序首页联调 |
| 2026-06-25 | 初始化 | sys_role, sys_role_button | codex | 补充用户小程序默认角色和首版接口权限，支持 mall-user 浏览、购物车、订单、售后、自提点和消息联调 |
| 2026-06-25 | 初始化 | sys_role_button | codex | 补充用户小程序下单、取消、支付单创建和售后申请权限 |
| 2026-06-25 | 修正 | ord_order | codex | 修正未支付关闭订单测试数据支付状态，避免误用部分退款状态 |
| 2026-06-26 | 初始化 | sys_task, ord_order, ord_order_item, wms_inventory_lock, sale_publish_period, sale_publish_sku, wms_inventory, sup_qualification, sup_contract, op_todo, prd_product, prd_sku | codex | 补充第一版系统任务测试数据，覆盖超时关单、支付提醒、截团生成、失败重试、对账报表、待办超时、供应商到期、低库存和搜索联想词同步 |
| 2026-06-26 | 修正 | sys_task | codex | 将早期系统任务测试样例编码统一到第一版已开发任务范围，避免杂项任务误导测试 |
| 2026-06-27 | 初始化 | sys_role_menu, sys_role_button | codex | 补齐运营后台和仓库后台测试角色菜单权限、系统权限只读按钮权限，避免登录后菜单为空或后台页面 403 |
| 2026-06-27 | 修正 | sys_role_menu, sys_role_button | codex | 将后台菜单与按钮权限补充 SQL 调整为幂等插入，避免重复执行初始化脚本时唯一键冲突 |
| 2026-06-27 | 初始化 | sup_supplier, sys_account, prd_product, sale_publish_period, ord_order, pay_trade, afs_after_sale, pur_purchase_order, wms_inbound_order, wms_inventory, wms_wave_batch, wms_delivery_order, fin_withdraw_apply, op_todo, msg_record, rpt_export_task, search_suggest_word | codex | 补充全页面全状态测试数据，覆盖用户端、角色工作台、供应商工作台、仓配H5、运营后台和仓库后台主要列表状态 |
| 2026-06-27 | 修正/初始化 | sys_region, sys_city, wms_warehouse, wms_zone, sup_supplier, sup_supplier_contact, sup_contract, usr_station, usr_user, usr_pickup_person, usr_leader, usr_station_leave, sys_account, sys_account_subject, prd_category, prd_product, prd_sku, prd_stock_spec, prd_rank_tag, sale_publish_period, ord_order, ord_order_item, ord_fulfillment_track, pay_refund_trade, afs_after_sale, pur_purchase_order, pur_delivery_order, wms_receive_record, wms_quality_file, wms_pick_item, wms_delivery_station, wms_driver_sign_record, wms_return_handover, wms_operation_log, fin_account_flow, fin_withdraw_apply, fin_supplier_settlement, op_todo, op_exception_record, msg_template, msg_record, rpt_export_task, search_suggest_word, sys_role_button | codex | 修复历史库已导入测试数据中文乱码，并幂等补强运营后台、仓库后台常用只读权限 |
| 2026-06-29 | 初始化 | sys_account, sys_role, sys_account_role, sys_account_data_scope, sys_role_button, wms_inbound_order, wms_inbound_item, wms_receive_record, wms_quality_file, wms_putaway_task, wms_inventory, wms_inventory_lock, wms_inventory_log, wms_wave_batch, wms_pick_task, wms_pick_item, wms_loading_order, wms_loading_item, wms_outbound_order, wms_delivery_order, wms_delivery_station, wms_driver_sign_record, wms_return_handover, wms_stocktake_order, wms_operation_log | codex | 补充仓配 H5 接口联调测试数据，新增 warehouse-h5 采购员/主管测试账号和 H5 主管只读权限，并覆盖收货、拣货、装车、配送、库存和主管汇总列表 |
| 2026-06-29 | 修正 | sys_account, sys_role_button | codex | 修正仓配 H5 联调 SQL：采购员/主管测试账号改为重复导入时更新密码、端口和状态，并将主管按钮权限字段从 resource_code/sort_no 修正为 module_code/risk_level |
| 2026-06-30 | 初始化 | wms_warehouse, wms_zone, wms_location, wms_driver, wms_line, wms_line_station, wms_inbound_order, wms_inbound_item, wms_receive_record, wms_quality_file, wms_putaway_task, wms_inventory, wms_inventory_lock, wms_inventory_log, wms_wave_batch, wms_pick_task, wms_pick_item, wms_loading_order, wms_loading_item, wms_outbound_order, wms_delivery_order, wms_delivery_station, wms_driver_sign_record, wms_return_handover, wms_stocktake_order, wms_operation_log | codex | 补强仓配 H5 每页至少 6 条联调数据，新增 H5_MORE 前缀样例覆盖入库、上架、库存、拣货、装车、配送、回仓、盘点和操作日志列表 |
| 2026-06-30 | 改表 | mall 全部单列 BIGINT 主键业务表 | codex | 执行 `Sql/auto-increment-primary-keys-20260630.sql`，将 103 张业务表 `id` 主键改为 `AUTO_INCREMENT`，中间件字符串主键表保持不变 |
| 2026-06-30 | 修正 | mall 全部自增主键 id 注释 | codex | 执行 `Sql/fix-auto-increment-id-comments-20260630.sql`，将自增改造中受客户端字符集影响的 `id` 注释恢复为 `主键` |
| 2026-07-01 | 初始化 | sys_file_asset, prd_product, prd_sku, sale_publish_period, sale_publish_sku | codex | 补齐用户端 H5 首页活动图接口资源和活动页商品列表联调数据，覆盖鲜果、今日上新和早餐烘焙活动编码 |
| 2026-07-01 | 初始化 | prd_category, sys_file_asset, prd_product, prd_sku, sale_publish_period, sale_publish_sku | codex | 补齐用户端 H5 首页与分类页接口数据，新增 6 个前台分类和每类 10 个广州在线团期可售商品 |
| 2026-07-01 | 修正 | sys_file_asset | codex | 将用户端 H5 分类图标、首页 Banner 和促销活动图资源统一由 SVG 调整为现有 JPG 图片，并补齐水果/蔬菜前台分类图标幂等数据 |
| 2026-07-01 | 初始化/修正 | prd_product, prd_sku, sale_publish_period, sale_publish_sku | codex | 补齐用户端 H5 水果/蔬菜分类可售商品，并为 8 个前台分类补充多规格 SKU 与在线团期发布数据，支持多规格加购联调 |
| 2026-07-01 | 初始化/修正 | prd_category, prd_product | codex | 补齐用户端 H5 前台二级类目数据，并将 H5 演示商品归类到二级类目，支持分类页一级汇总和二级筛选联调 |
| 2026-07-01 | 初始化/修正 | sys_file_asset, prd_product, prd_sku, sale_publish_period, sale_publish_sku | codex | 补齐用户端 H5 运营活动页活动图和可售商品数据，支持 HOME_MAIN、ORCHARD_DIRECT、TODAY_NEW、BREAKFAST_BAKERY 活动列表联调 |
| 2026-07-01 | 初始化/修正 | prd_product, prd_sku, sale_publish_period, sale_publish_sku | codex | 补齐用户端 H5 旧详情商品 ID 610001 的可售多规格数据，兼容历史兜底商品和直接访问详情接口 |
| 2026-07-04 | 建表/初始化 | usr_product_arrival_notice, usr_station_apply, usr_user_favorite, usr_browse_history | codex | 补齐用户端 H5 截图对齐所需收藏、浏览历史、商品通知、提货人、团长申请和账号安全服务页接口数据，新增到货提醒与团长申请表 |
| 2026-07-05 | 初始化/修正 | ord_cart, ord_order, ord_order_item, ord_fulfillment_track, pay_trade, afs_after_sale, afs_after_sale_item, afs_return_record, usr_comment, msg_record | codex | 补齐用户端 H5 去假数据后的联调测试数据，覆盖购物车、订单、支付、售后、评价和消息页面真实接口展示 |
| 2026-07-05 | 修正 | prd_product, prd_sku, ord_order, ord_order_item, afs_after_sale, afs_return_record, usr_comment, msg_record | codex | 规范用户端 H5 历史演示数据展示文案和图片路径，避免接口返回页面覆盖/测试/mock 等前端假数据痕迹 |
| 2026-07-05 | 修正 | usr_pickup_person, ord_order | codex | 规范用户端 H5 提货人接口和订单快照中的默认/测试文案，避免结算页、支付结果页展示演示提货人 |
| 2026-07-05 | 接口/修正 | sys_file_asset | codex | 修复用户端 H5 乱码文案，新增订单评价和售后申请图片上传接口，上传图片复用 sys_file_asset 记录文件元数据 |
| 2026-07-06 | 建表/初始化 | sale_publish_product_item, sale_activity_publish_item, sys_city, usr_station, prd_product, prd_sku, sale_publish_period, sale_publish_sku | codex | 新增团期发布商品展示宽表和活动发布商品绑定表，小程序商品列表、分类、搜索、活动页统一读取发布商品快照，并补齐广州/珠海测试自提点联调商品数据 |
| 2026-07-06 | 初始化/修正 | prd_category, prd_product, prd_sku, sale_publish_period, sale_publish_sku, sale_publish_product_item, sale_activity_publish_item | codex | 恢复广州和珠海用户端当前在线团期，补齐 24 个前台二级展示类目，给珠海测试自提点追加商品数据并重建活动绑定，确保首页、分类页、活动页有足量真实接口数据 |
| 2026-08-05 | 初始化 | sys_menu, sys_role_menu, sys_role_button | chenfan（Claude Code 协助） | 运营/仓库后台改版：admin 由「大页+Tab」重构为独立多页路由，补齐 35 条二级页面菜单（90xxxx 段）；wms 新增「采购到仓」页菜单；绑定 platform_admin 全量 admin 菜单、wms_supervisor 全量 wms 菜单；补充商品审核/团期发布下架、售后退款、提现审核/执行分账/佣金扣回、报表导出/权限分配/配置修改/任务触发、到货确认/出库发车/库存冻结等高风险按钮权限。仅新增不改既有行 |
| 2026-08-07 | 建表/接口 | sale_activity | codex | 新增活动运营主表，活动商品继续关联 sale_activity_publish_item；补齐活动、消息、报表只读接口的数据基础 |
| 2026-08-07 | 初始化 | sys_role_button, sys_config | codex | 补齐系统配置、日志、任务、榜单标签、用户、团长审核评分、活动、消息、报表只读权限，并新增退款率与缺货率风控阈值配置 |
| 2026-08-09 | Create/backfill | wms_business_snapshot, sys_role_button | codex | Batch 1 WMS read model: persist product, SKU, supplier, station, account and location display snapshots for existing WMS rows; add WMS supplier-name read permission; no business status mutation. |
| 2026-08-29 | 初始化/修正 | sys_account, sys_account_subject | codex | 补充用户端 H5 真实登录测试账号并绑定 usr_user 主体，前端登录后按 subjectId 访问用户业务数据，避免多账号串数据 |
| 2026-08-29 | 建表 | evt_outbox, evt_consume_record | codex | 增加事件 Outbox、消费幂等、重试和死信基础表，支撑 RocketMQ 可靠投递 |
| 2026-08-29 | 改表 | pay_refund_trade | codex | 增加 order_item_id，使退款成功事件可关联商品行并触发佣金扣回 |
| 2026-08-29 | 改表 | pay_trade, fin_withdraw_apply | codex | 增加支付失败原因、提现渠道打款流水号和渠道失败原因，分离审核备注 |
| 2026-08-29 | 建表/改表 | wms_outbound_recheck, ord_order_item, ord_pickup_confirm_record | codex | 新增出库复检状态记录；订单商品行绑定配送站记录，并以订单商品行和请求键复合唯一约束持久化核销幂等，阻断未复检装车和跨配送批次核销。 |
| 2026-08-29 | 改表 | pay_refund_trade, fin_commission_detail, fin_account_flow | codex | 退款单持久化退款数量；佣金明细记录累计扣回金额、数量和最近幂等键；账户流水业务键唯一，支撑按退款数量精确扣佣与重复事件幂等。 |
| 2026-08-29 | 改表/回填 | pay_fund_flow, pay_refund_trade | codex | 增加退款资金流水 `(biz_no, flow_type)` 唯一键；仅对可唯一映射的历史售后商品行回填待退款/失败退款单的订单商品和数量，无法映射记录由发布 preflight 阻断并转人工处理。 |
| 2026-08-30 | 修正 | fin_account_flow, pay_fund_flow | codex | 将唯一索引幂等创建改为 MySQL 8.4 兼容的 `information_schema.statistics` 条件检查与 `PREPARE/EXECUTE` 标准 DDL；创建前输出业务键重复数据 preflight，重复时禁止迁移。 |
| 2026-08-30 | 修正 | fin_account_flow, pay_fund_flow | codex | 将退款流水唯一索引迁移前的两项重复数据校验改为重复组计数；任一计数非零时以 MySQL `SIGNAL SQLSTATE '45000'` 硬失败，两个索引仅在两项校验均通过后按条件创建，避免半迁移。 |
| 2026-08-30 | 修正 | fin_account_flow, pay_fund_flow | codex | 移除两项退款流水重复预检的软删除过滤，使预检覆盖全表并与后续普通唯一索引语义一致，避免软删除重复键绕过门禁后形成半迁移。 |
| 2026-08-30 | 改表 | evt_outbox | codex | 增加发布租约持有者和到期时间，补充 PROCESSING 状态及领取索引，支持多实例 CAS 领取与崩溃后租约恢复。 |
| 2026-08-30 | 改表/唯一索引 | afs_after_sale, pay_refund_trade | codex | 售后单持久化当前有效退款单号；创建 `(after_sale_id, order_item_id)` 唯一索引前硬校验重复组，阻断不同请求键重复创建同一售后商品退款。 |
| 2026-09-09 | 改表/唯一索引 | afs_after_sale | codex | 增加用户售后申请幂等键 `idempotent_key`，建立 `(user_id, idempotent_key)` 唯一约束；重放返回首次售后，指纹不一致返回409。 |
| 2026-08-30 | 改表/回填/硬门禁 | afs_after_sale, pay_refund_trade | codex | 唯一映射回填 `current_refund_no`；对 NULL 指纹、多商品售后、全表含软删除重复、处理中退款异常和唯一索引覆盖偏差执行 `SIGNAL` 阻断。 |
| 2026-08-30 | 建表/改表/回填 | ord_order_item, ord_order_item_aftersale_reservation, ord_order_item_refund_record | codex | 订单商品域新增活动售后数量原子占用及 `refund_no + order_item_id` 退款数量幂等账本，退款成功累计 `refunded_qty`，撤销/驳回释放占用。 |
# 2026-08-30
- 新增 `pur_purchase_shortage_record`、`pur_purchase_replenish_record`，供应商缺货反馈和补充供货按采购明细幂等落库，并由采购服务创建运营异常与 Outbox 事件。
- 新增 `pay_wechat_notification` 微信支付 v3 通知幂等记录表，保存证书序列号、原文摘要和处理状态。
- 新增 `usr_wechat_identity` 微信小程序身份绑定表，以 `app_id + open_id` 唯一关联用户主体；`session_key` 不落库。
- 2026-08-30 | 修正 | pur_delivery_item, pur_purchase_item | codex | 供应商送货创建按采购明细累计已提交数量校验，阻断跨送货单超量；缺货接口校验路径采购单与明细归属。
- 2026-08-30 | 修正 | auth/gateway | codex | Token 验签按 tokenUse 选择唯一密钥并采用常量时间比较，新增主体类型/主体 ID 透传，支付通知路径在网关公开但仍由下游验签。
- 2026-08-31 | 建表/部署门禁 | sys_schema_migration、deploy 初始化脚本 | codex | 生产初始化仅加载 DDL、隔离测试 fixture；记录 mall.sql SHA-256 checksum 供 preflight 校验；应用、Nacos、XXL-Job 使用独立数据库账号和最小库级授权。
- 2026-09-02 | 发布迁移可复现性 | `mall.sql` 迁移段标记、`migration-manifest.tsv`、fresh/upgrade 脚本 | codex | DDL 仍只存在于 `mall.sql`；按不可变版本段记录 SHA-256，fresh install 记录全部段，生产升级仅执行未登记段，preflight 校验完整版本清单，禁止继续使用整份可变 SQL 的单一 checksum。
- 2026-09-02 | 用户文件对象存储 | sys_file_asset | codex | 增加上传申请幂等键、对象键、Content-Type、过期时间和 ETag；C 端改为 MinIO 预签名 POST 直传，服务端校验对象元数据后激活。
- 2026-09-02 | 生产 fixture 隔离修复 | deploy MySQL 初始化脚本 | codex | DDL 初始化同时过滤 `INSERT INTO` 与 `INSERT IGNORE INTO`，防止测试订单/支付/WMS fixture 进入生产；新增显式生产种子段加载器，仅执行审核过的权限种子。
- 2026-08-31 | 建表/事件闭环 | fin_supplier_inbound_basis | codex | 供应商 INBOUND_RECEIVED 事件落地收货数量、拒收数量和幂等键，供财务结算依据领域服务消费。
- 2026-08-31 | 部署初始化 | production seed | codex | MySQL 初始化拆分为 DDL 与正式基础字典两步；正式 seed 在“全模块页面状态测试数据”标记前硬停止，生产不会加载测试账号和业务 fixture。
2026-08-31：pay_trade 增加微信预支付响应缓存字段及过期时间，避免同一幂等请求重复调用渠道。
2026-09-02：usr_wechat_identity 增加 app_id + user_id 唯一约束；预支付按当前小程序 AppID 隔离 OpenID，历史重复绑定在迁移时硬失败。
# 2026-09-02：WMS 入库明细增加 delivery_item_id、purchase_item_id，支持按商品行分批收货和稳定事件回写。

2026-09-03：`pay_trade` 增加 `sandbox_confirm_key` 及唯一索引，Sandbox 支付确认持久化首次业务幂等键；隔离 fixture 增加 `sandbox-mini-app + sandbox:ACC_TEST_USER_H5` 的受控 C 端身份绑定。

2026-09-03：订单商品行增加配送站绑定索引；WMS 截团履约事件保留稳定 `orderItemId` 并生成波次、拣货、装车、出库、配送及站点记录，通过 `ORDER_ITEM_DELIVERY_BOUND` Outbox 幂等回写 `delivery_station_id`；待出库记录的操作人和时间改为可空，禁止生成阶段伪造出库事实。

2026-09-07：为 WMS 主管、收货员、拣货员、装车员和司机追加最小写权限种子；WMS 写接口不再以 `warehouse-h5` 端标识绕过按钮权限，复检查询权限同步补齐；权限种子同时纳入 `2026-09-07-wms-write-authorities-v1` 版本化升级，已有数据库不会漏授权。
### 2026-09-02

- `fin_supplier_inbound_basis` 追加 `delivery_item_id`、`purchase_item_id` 及索引，收货结算依据按稳定商品行记录，支持分批收货幂等。
- `fin_split_flow` 初始建表增加 `retry_count`、`last_retry_key`，并在文件末尾追加基于 `information_schema.columns` 的向前兼容逐列迁移，用于失败分账恢复且可幂等重复执行。
- 订单初次库存锁改为 `INVENTORY_LOCK_REQUESTED -> INVENTORY_LOCKED / INVENTORY_LOCK_FAILED` Outbox 事件链；`inventory_lock_status` 契约补充 `80=锁定失败`。锁定成功由 Trade 以条件更新 `10 -> 20` 并仅生成一次 `ORDER_CREATED`，确定性失败以 `10 -> 80` 系统关单；支付预下单只接受 `20=已锁定`。库存请求/锁定/释放/已售结果统一携带按 `periodId + skuId` 聚合的稳定 `items` 投影。
- 库存 Saga 补偿扫描扩展到 `50=释放异常`、`60=转已售请求中`、`70=释放请求中`；仅对停滞记录按独立 attempt key 调用 WMS 原领域幂等命令，失败回写重试次数、下次重试时间和原因，最多自动重试 3 次，禁止使用事件版本充当重试次数。

### 2026-09-08

- `usr_station_leave` 增加团期与申请幂等键，新增 `usr_station_period_availability`，为站点团期休假停单提供唯一状态记录。
- `fin_withdraw_apply` 增加主体幂等键及收款账号 AES-GCM 密文、末四位和密钥版本字段；`receive_account_no` 新写数据仅保存掩码。
- `fin_account_flow` 删除错误的 `biz_no` 单列唯一索引，改为 `(account_id, biz_no, flow_type)`，允许同一提现单记录冻结、撤回/驳回和成功等不同类型流水，同时阻断同类型重复记账。
- `ord_pickup_confirm_record` 增加订单、来源、操作后数量/状态和首次响应快照，保证核销幂等重放稳定。
- 新增 `op_exception_item`，异常数量按稳定订单商品行落库，唯一键为 `(station_id, order_item_id, idempotent_key)`。
- `sys_operation_log` 补齐主体、权限、数据范围、幂等键、前后状态、traceId 和环境字段；旧到货确认权限停用，核销权限统一为 `station:order:pickup`，新增异常上报权限。
- 休假审核由 Station 领域在同一事务内锁定休假单和站点，审核通过后 upsert `usr_station_period_availability` 并写审计 Outbox；C 端站点列表、加购和下单统一读取团期可用状态。新增 `station:leader-audit:approve` 最小权限，并为已有团期级已通过休假补写不可用状态。

2026-09-09：`evt_outbox` 增加 `producer_service`，历史行回填 `legacy-unassigned`；Outbox 发布领取、状态迁移、死信恢复、指标和幂等查找均按生产服务隔离，新增 `(producer_service, status, next_retry_at, lease_until, id)` 索引，同时保留全局业务唯一键。
