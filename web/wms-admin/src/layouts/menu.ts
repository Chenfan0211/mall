// 仓库后台菜单分组配置。icon 为 Lucide 图标名。
// 按仓配作业链路分组：工作台 → 采购到仓 → 库存 → 出库 → 配送回仓 → 系统。

export interface MenuItem {
    title: string;
    path: string;
    icon: string;
    code?: string;
    permission?: string;
}

export interface MenuGroup {
    group: string;
    icon: string;
    items: MenuItem[];
}

export const menuGroups: MenuGroup[] = [
    {
        group: '工作台',
        icon: 'LayoutDashboard',
        items: [
            { title: '主管工作台', path: '/supervisor', icon: 'LayoutDashboard', code: 'Hub', permission: 'wms:inbound:view' }
        ]
    },
    {
        group: '采购到仓',
        icon: 'Truck',
        items: [
            { title: '采购到仓', path: '/purchase-inbound', icon: 'Truck', code: 'PO', permission: 'purchase:order:view' },
            { title: '收货入库', path: '/inbound', icon: 'PackageCheck', code: 'IN', permission: 'wms:inbound:view' },
            { title: '上架作业', path: '/putaway', icon: 'ArrowUpToLine', code: 'UP', permission: 'wms:putaway:view' }
        ]
    },
    {
        group: '库存',
        icon: 'Boxes',
        items: [
            { title: '库存管理', path: '/inventory', icon: 'Boxes', code: 'Stock', permission: 'wms:inventory:view' },
            { title: '库存流水', path: '/stock-flow', icon: 'ArrowLeftRight', code: 'Flow', permission: 'wms:inventory-log:view' }
        ]
    },
    {
        group: '出库作业',
        icon: 'PackageOpen',
        items: [
            { title: '出库单据', path: '/outbound', icon: 'FileOutput', code: 'OUT', permission: 'wms:outbound:view' },
            { title: '波次拣货', path: '/picking', icon: 'ListChecks', code: 'Pick', permission: 'wms:pick:view' },
            { title: '装车出库', path: '/loading', icon: 'PackageOpen', code: 'Load', permission: 'wms:loading:view' }
        ]
    },
    {
        group: '配送回仓',
        icon: 'Route',
        items: [
            { title: '配送线路', path: '/delivery', icon: 'Route', code: 'Line', permission: 'wms:delivery:view' },
            { title: '回仓处理', path: '/return', icon: 'Undo2', code: 'Return', permission: 'wms:return:view' }
        ]
    },
    {
        group: '系统',
        icon: 'Settings',
        items: [
            { title: '基础数据', path: '/base', icon: 'Settings', code: 'Base', permission: 'wms:warehouse:view' },
            { title: '操作日志', path: '/operation-log', icon: 'ScrollText', code: 'Log', permission: 'wms:operation-log:view' }
        ]
    }
];
