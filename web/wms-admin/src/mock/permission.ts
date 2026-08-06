// 假权限数据：仓库岗位角色 → 权限码集合（菜单码 + 按钮码）。
// - WMS_SUPERVISOR（仓库主管）用通配 '*' 代表全量；
// - 收货组/出库组/配送组按作业链路列举具体码，用于演示菜单动态渲染与未授权拦截。
// 菜单码需与 layouts/menu.ts 的 item.permission、router meta.permission 对齐；
// 按钮码与页面内 v-perm="'code'" 对齐（对应 Sql 中 wms 高风险按钮：到货确认/出库发车/库存冻结）。
// 后端就绪后：登录/权限接口返回同结构，替换 getPermissionsByRole 即可，前端渲染逻辑不变。

export const rolePermissions: Record<string, string[]> = {
    // 仓库主管：全量
    WMS_SUPERVISOR: ['*'],
    // 收货组：采购到仓 → 收货入库 → 上架 + 库存查看
    WMS_INBOUND: [
        'wms:supervisor', 'wms:purchase', 'wms:inbound', 'wms:putaway',
        'wms:inventory', 'wms:stock-flow',
        // 按钮
        'wms:purchase:confirm', 'wms:inventory:freeze'
    ],
    // 出库组：出库单 → 波次拣货 → 装车出库 + 库存查看
    WMS_OUTBOUND: [
        'wms:supervisor', 'wms:outbound', 'wms:picking', 'wms:loading',
        'wms:inventory', 'wms:stock-flow',
        // 按钮
        'wms:outbound:confirm', 'wms:loading:dispatch'
    ],
    // 配送组：配送线路 → 回仓处理
    WMS_DELIVERY: [
        'wms:supervisor', 'wms:delivery', 'wms:return'
    ]
};

// 假数据：按登录用户名映射岗位角色（约定 wms_in/wms_out/wms_dlv，其余默认仓库主管）
const usernameRole: Record<string, string> = {
    wms_in: 'WMS_INBOUND',
    wms_out: 'WMS_OUTBOUND',
    wms_dlv: 'WMS_DELIVERY'
};

export function roleCodeByUsername(username: string): string {
    return usernameRole[username] ?? 'WMS_SUPERVISOR';
}

// 岗位角色的中文名（底部用户卡片展示）
export const roleNameMap: Record<string, string> = {
    WMS_SUPERVISOR: '仓库主管',
    WMS_INBOUND: '收货组',
    WMS_OUTBOUND: '出库组',
    WMS_DELIVERY: '配送组'
};

// 按角色码取权限码集合（未知角色兜底全量，避免开发期误锁死）
export function getPermissionsByRole(roleCode: string): string[] {
    return rolePermissions[roleCode] ?? ['*'];
}
