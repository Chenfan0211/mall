// 假权限数据：角色 → 权限码集合（菜单码 + 按钮码）。
// - PLATFORM_ADMIN 用通配 '*' 代表全量，看到全部菜单/按钮；
// - 其余角色列举具体码，用于演示菜单动态渲染与未授权拦截。
// 菜单码需与 layouts/menu.ts 的 item.permission、router meta.permission 对齐；
// 按钮码与页面内 v-perm="'code'" 对齐（并对应 Sql 中 sys_role_button 的按钮权限）。
// 后端就绪后：登录接口 / 权限接口返回同结构，替换 getPermissionsByRole 即可，前端渲染逻辑不变。
import { accounts, roles } from './system';

export const rolePermissions: Record<string, string[]> = {
    // 平台管理员：全量
    PLATFORM_ADMIN: ['*'],
    // 城市运营：运营中心 + 商品团期 + 交易履约 + 自提点团长
    CITY_OP: [
        'operation:dashboard', 'operation:todo', 'operation:exception', 'operation:city-rank',
        'product:product', 'sale:period',
        'trade:order', 'trade:fulfillment', 'aftersale:after-sale', 'trade:stockout',
        'station:list', 'station:audit', 'station:leave', 'station:sign', 'station:score',
        // 按钮
        'operation:todo:approve', 'operation:todo:reject', 'product:audit', 'product:offline'
    ],
    // 财务专员：运营驾驶舱 + 财务风控 + 报表
    FINANCE: [
        'operation:dashboard',
        'finance:split', 'finance:commission', 'finance:withdraw',
        'finance:reconciliation', 'finance:risk-fund', 'finance:risk-rules',
        'report:list',
        // 按钮
        'finance:withdraw:approve', 'finance:withdraw:pay'
    ],
    // 采购员：运营驾驶舱 + 供应商采购
    PURCHASER: [
        'operation:dashboard',
        'supplier:profile', 'purchase:order', 'delivery:order', 'supplier:aftersale', 'finance:supplier-settlement'
    ],
    // 风控专员：驾驶舱 + 异常中心 + 异常资金 + 风控规则 + 用户中心
    RISK: [
        'operation:dashboard', 'operation:exception',
        'finance:risk-fund', 'finance:risk-rules',
        'user:list'
    ]
};

// 按登录用户名推断角色码（假数据：匹配 accounts 表；未匹配默认平台管理员）
export function roleCodeByUsername(username: string): string {
    const acc = accounts.find((a) => a.username === username);
    if (!acc) return 'PLATFORM_ADMIN';
    const role = roles.find((r) => r.roleName === acc.role);
    return role?.roleCode ?? 'PLATFORM_ADMIN';
}

// 按角色码取权限码集合（假数据：未知角色兜底全量，避免开发期误锁死）
export function getPermissionsByRole(roleCode: string): string[] {
    return rolePermissions[roleCode] ?? ['*'];
}
