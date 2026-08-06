// 系统管理 mock 数据：后台账号 / 角色 / 权限菜单 / 基础配置 / 数据字典 / 系统任务 / 操作日志。
type TagType = 'pri' | 'ok' | 'warn' | 'danger';

export interface StatusMeta { text: string; type: TagType }

// ===== 后台账号 =====
export interface AccountRow {
    id: number;
    username: string;
    realName: string;
    role: string;
    dataScope: string;   // 数据范围
    phone: string;
    lastLogin: string;
    status: string;
}

export const accountStatusMap: Record<string, StatusMeta> = {
    enabled: { text: '启用', type: 'ok' },
    disabled: { text: '停用', type: 'danger' }
};

export const accounts: AccountRow[] = [
    { id: 1, username: 'admin', realName: '超级管理员', role: '平台管理员', dataScope: '全部', phone: '138****0001', lastLogin: '08-05 08:32', status: 'enabled' },
    { id: 2, username: 'op_hz', realName: '张运营', role: '城市运营', dataScope: '杭州', phone: '138****0102', lastLogin: '08-05 09:10', status: 'enabled' },
    { id: 3, username: 'fin_01', realName: '赵财务', role: '财务专员', dataScope: '全部', phone: '138****0203', lastLogin: '08-04 18:22', status: 'enabled' },
    { id: 4, username: 'pur_01', realName: '王采购', role: '采购员', dataScope: '华东仓', phone: '138****0304', lastLogin: '08-04 16:40', status: 'enabled' },
    { id: 5, username: 'risk_01', realName: '李风控', role: '风控专员', dataScope: '全部', phone: '138****0405', lastLogin: '08-03 11:05', status: 'disabled' }
];

// ===== 角色 =====
export interface RoleRow {
    id: number;
    roleCode: string;
    roleName: string;
    dataScope: string;
    memberCount: number;
    remark: string;
    builtin: boolean;   // 内置角色不可删除
}

export const roles: RoleRow[] = [
    { id: 1, roleCode: 'PLATFORM_ADMIN', roleName: '平台管理员', dataScope: '全部数据', memberCount: 2, remark: '拥有全部菜单与操作权限', builtin: true },
    { id: 2, roleCode: 'CITY_OP', roleName: '城市运营', dataScope: '本城市', memberCount: 6, remark: '运营中心、商品团期、履约、团长', builtin: true },
    { id: 3, roleCode: 'FINANCE', roleName: '财务专员', dataScope: '全部数据', memberCount: 3, remark: '财务风控、报表、提现审核', builtin: true },
    { id: 4, roleCode: 'PURCHASER', roleName: '采购员', dataScope: '本仓库', memberCount: 4, remark: '供应商采购、送货单、结算', builtin: false },
    { id: 5, roleCode: 'RISK', roleName: '风控专员', dataScope: '全部数据', memberCount: 2, remark: '风控规则、异常资金、用户风险', builtin: false }
];

// ===== 权限菜单树（三层：菜单 → 按钮 → 数据）=====
export interface PermNode {
    id: number;
    label: string;
    type: 'menu' | 'button';
    code: string;
    children?: PermNode[];
}

export const permTree: PermNode[] = [
    {
        id: 1, label: '运营中心', type: 'menu', code: 'operation', children: [
            { id: 11, label: '运营驾驶舱', type: 'menu', code: 'operation:dashboard' },
            { id: 12, label: '待办中心', type: 'menu', code: 'operation:todo', children: [
                { id: 121, label: '通过', type: 'button', code: 'operation:todo:approve' },
                { id: 122, label: '驳回', type: 'button', code: 'operation:todo:reject' }
            ] },
            { id: 13, label: '异常中心', type: 'menu', code: 'operation:exception' }
        ]
    },
    {
        id: 2, label: '商品与团期', type: 'menu', code: 'product', children: [
            { id: 21, label: '商品中心', type: 'menu', code: 'product:list', children: [
                { id: 211, label: '审核', type: 'button', code: 'product:audit' },
                { id: 212, label: '下架', type: 'button', code: 'product:offline' }
            ] },
            { id: 22, label: '团期管理', type: 'menu', code: 'sale:period' }
        ]
    },
    {
        id: 6, label: '财务风控', type: 'menu', code: 'finance', children: [
            { id: 63, label: '提现审核', type: 'menu', code: 'finance:withdraw', children: [
                { id: 631, label: '审核通过', type: 'button', code: 'finance:withdraw:approve' },
                { id: 632, label: '打款', type: 'button', code: 'finance:withdraw:pay' }
            ] }
        ]
    }
];

// ===== 基础配置 =====
export interface ConfigRow {
    key: string;
    name: string;
    value: string;
    group: string;
    remark: string;
}

export const configs: ConfigRow[] = [
    { key: 'order.auto_cancel_minutes', name: '订单超时自动取消(分钟)', value: '30', group: '交易', remark: '待付款订单超时未支付自动取消' },
    { key: 'sale.cutoff_lead_hours', name: '截团提前量(小时)', value: '12', group: '团期', remark: '配送日前多少小时截团' },
    { key: 'aftersale.apply_days', name: '售后可申请期限(天)', value: '7', group: '售后', remark: '订单完成后可申请售后天数' },
    { key: 'withdraw.min_amount', name: '最低提现金额(元)', value: '10', group: '财务', remark: '低于该金额不可发起提现' },
    { key: 'withdraw.deposit_locked', name: '押金不可提现', value: 'true', group: '财务', remark: '押金仅解除合同手动释放后可提，系统层锁定' },
    { key: 'wms.reinspect_ratio', name: '复检抽检比例(%)', value: '20', group: '仓配', remark: '出库复检抽检比例' }
];

// ===== 数据字典 =====
export interface DictType {
    typeCode: string;
    typeName: string;
    itemCount: number;
}

export const dictTypes: DictType[] = [
    { typeCode: 'order_status', typeName: '订单状态', itemCount: 7 },
    { typeCode: 'aftersale_type', typeName: '售后类型', itemCount: 2 },
    { typeCode: 'settle_deduct', typeName: '结算扣项类型', itemCount: 4 },
    { typeCode: 'risk_level', typeName: '风险等级', itemCount: 3 }
];

export interface DictItem {
    typeCode: string;
    itemValue: string;
    itemLabel: string;
    sort: number;
    enabled: boolean;
}

export const dictItems: Record<string, DictItem[]> = {
    order_status: [
        { typeCode: 'order_status', itemValue: '10', itemLabel: '待付款', sort: 1, enabled: true },
        { typeCode: 'order_status', itemValue: '20', itemLabel: '已支付', sort: 2, enabled: true },
        { typeCode: 'order_status', itemValue: '30', itemLabel: '拣货中', sort: 3, enabled: true },
        { typeCode: 'order_status', itemValue: '40', itemLabel: '配送中', sort: 4, enabled: true },
        { typeCode: 'order_status', itemValue: '50', itemLabel: '待自提', sort: 5, enabled: true },
        { typeCode: 'order_status', itemValue: '60', itemLabel: '已完成', sort: 6, enabled: true },
        { typeCode: 'order_status', itemValue: '70', itemLabel: '已取消', sort: 7, enabled: true }
    ],
    risk_level: [
        { typeCode: 'risk_level', itemValue: 'P0', itemLabel: '高危', sort: 1, enabled: true },
        { typeCode: 'risk_level', itemValue: 'P1', itemLabel: '中危', sort: 2, enabled: true },
        { typeCode: 'risk_level', itemValue: 'P2', itemLabel: '低危', sort: 3, enabled: true }
    ]
};

// ===== 系统任务（XXL-Job 视角，只读监控 + 手动触发）=====
export interface JobRow {
    id: number;
    jobName: string;
    cron: string;
    handler: string;
    lastRun: string;
    lastResult: string;
    status: string;
}

export const jobStatusMap: Record<string, StatusMeta> = {
    running: { text: '运行中', type: 'ok' },
    paused: { text: '已暂停', type: 'warn' }
};

export const jobResultMap: Record<string, StatusMeta> = {
    success: { text: '成功', type: 'ok' },
    fail: { text: '失败', type: 'danger' }
};

export const jobs: JobRow[] = [
    { id: 1, jobName: '订单超时取消', cron: '0 */5 * * * ?', handler: 'orderTimeoutCancelJob', lastRun: '08-05 09:30', lastResult: 'success', status: 'running' },
    { id: 2, jobName: '团期自动截团', cron: '0 0 20 * * ?', handler: 'saleCutoffJob', lastRun: '08-04 20:00', lastResult: 'success', status: 'running' },
    { id: 3, jobName: '分账重试', cron: '0 */10 * * * ?', handler: 'settleRetryJob', lastRun: '08-05 09:20', lastResult: 'fail', status: 'running' },
    { id: 4, jobName: '报表汇总', cron: '0 0 6 * * ?', handler: 'reportSummaryJob', lastRun: '08-05 06:00', lastResult: 'success', status: 'running' },
    { id: 5, jobName: 'ES 商品索引同步', cron: '0 0 3 * * ?', handler: 'esProductSyncJob', lastRun: '08-05 03:00', lastResult: 'success', status: 'paused' }
];

// ===== 操作日志（高风险动作留痕）=====
export interface LogRow {
    id: number;
    time: string;
    operator: string;
    module: string;
    action: string;
    target: string;
    ip: string;
    highRisk: boolean;   // 发布/下架/退款/分账/提现/库存/导出
}

export const logs: LogRow[] = [
    { id: 1, time: '08-05 09:41:22', operator: '赵财务', module: '提现审核', action: '审核通过', target: 'WD20260805003 ￥8,600', ip: '10.12.3.5', highRisk: true },
    { id: 2, time: '08-05 09:38:10', operator: '张运营', module: '团期管理', action: '发布团期', target: '0806 杭州蔬果团', ip: '10.12.3.8', highRisk: true },
    { id: 3, time: '08-05 09:30:55', operator: '李风控', module: '异常资金', action: '手工调整', target: 'FLW20260804012', ip: '10.12.3.11', highRisk: true },
    { id: 4, time: '08-05 09:12:03', operator: '王采购', module: '供应商结算', action: '导出结算单', target: '2026-07 华东仓', ip: '10.12.3.14', highRisk: true },
    { id: 5, time: '08-05 08:50:41', operator: '张运营', module: '商品中心', action: '编辑商品', target: 'SPU100234 有机番茄', ip: '10.12.3.8', highRisk: false },
    { id: 6, time: '08-05 08:33:17', operator: 'admin', module: '权限与账号', action: '登录', target: '后台登录', ip: '10.12.3.2', highRisk: false }
];
