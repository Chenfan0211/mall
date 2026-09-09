// 运营后台菜单分组配置。icon 为 Lucide 图标名。
// path 对应路由；permission 预留权限码（第 2 阶段接权限时用）。

export interface MenuItem {
    title: string;
    path: string;
    icon: string;
    permission?: string;
    badge?: string;
}

export interface MenuGroup {
    group: string;
    icon: string;
    items: MenuItem[];
}

export const menuGroups: MenuGroup[] = [
    {
        group: '运营中心',
        icon: 'LayoutDashboard',
        items: [
            { title: '运营驾驶舱', path: '/dashboard', icon: 'LayoutDashboard', permission: 'operation:dashboard:view' },
            { title: '待办中心', path: '/operation/todo', icon: 'ListTodo', permission: 'operation:todo:view' },
            { title: '异常中心', path: '/operation/exception', icon: 'TriangleAlert', permission: 'operation:exception:view' },
            { title: '城市排行', path: '/operation/city-rank', icon: 'Trophy', permission: 'report:snapshot:view' }
        ]
    },
    {
        group: '商品与团期',
        icon: 'Package',
        items: [
            { title: '商品中心', path: '/product-sale', icon: 'Package', permission: 'product:product:view' },
            { title: '团期管理', path: '/product/group-period', icon: 'CalendarDays', permission: 'sale:period:view' }
        ]
    },
    {
        group: '交易履约',
        icon: 'ClipboardList',
        items: [
            { title: '订单中心', path: '/fulfillment', icon: 'ClipboardList', permission: 'trade:order:view' },
            { title: '履约跟踪', path: '/fulfillment/track', icon: 'Route', permission: 'trade:fulfillment:view' },
            { title: '售后中心', path: '/fulfillment/after-sale', icon: 'RotateCcw', permission: 'aftersale:after-sale:view' },
            { title: '缺货处理', path: '/fulfillment/shortage', icon: 'PackageX', permission: 'trade:stockout:view' }
        ]
    },
    {
        group: '自提点团长',
        icon: 'Store',
        items: [
            { title: '自提点管理', path: '/station-leader', icon: 'Store', permission: 'station:leader-audit:view' },
            { title: '团长审核', path: '/station/leader-audit', icon: 'UserCheck', permission: 'station:leader-audit:view' },
            { title: '休假管理', path: '/station/leave', icon: 'CalendarOff', permission: 'station:leader-audit:view' },
            { title: '签收到店追踪', path: '/station/sign-track', icon: 'MapPinCheck', permission: 'wms:driver-sign:view' },
            { title: '团长评分', path: '/station/leader-score', icon: 'Star', permission: 'station:leader-score:view' }
        ]
    },
    {
        group: '供应商采购',
        icon: 'Truck',
        items: [
            { title: '供应商管理', path: '/supplier-purchase', icon: 'Truck', permission: 'supplier:profile:view' },
            { title: '采购协同', path: '/supplier/purchase-order', icon: 'FileText', permission: 'purchase:order:view' },
            { title: '送货单追踪', path: '/supplier/delivery', icon: 'PackageSearch', permission: 'delivery:order:view' },
            { title: '供应商售后', path: '/supplier/after-sale', icon: 'Undo2', permission: 'aftersale:after-sale:view' },
            { title: '供应商结算', path: '/supplier/settlement', icon: 'Receipt', permission: 'finance:supplier-settlement:view' }
        ]
    },
    {
        group: '财务风控',
        icon: 'Wallet',
        items: [
            { title: '分账中心', path: '/finance-risk', icon: 'Wallet', permission: 'finance:split:view' },
            { title: '分佣中心', path: '/finance/commission', icon: 'Coins', permission: 'finance:commission:view' },
            { title: '提现审核', path: '/finance/withdraw', icon: 'BadgeDollarSign', permission: 'finance:withdraw:view' },
            { title: '对账中心', path: '/finance/reconciliation', icon: 'Scale', permission: 'finance:reconciliation:view' },
            { title: '异常资金', path: '/finance/risk-fund', icon: 'CircleDollarSign', permission: 'operation:exception:view' },
            { title: '风控规则', path: '/finance/risk-rules', icon: 'ShieldCheck', permission: 'system:config:view' }
        ]
    },
    {
        group: '用户营销',
        icon: 'Users',
        items: [
            { title: '用户中心', path: '/user-marketing', icon: 'Users', permission: 'user:user:view' },
            { title: '评论中心', path: '/marketing/comment', icon: 'MessageSquare', permission: 'user:user:view' },
            { title: '活动运营', path: '/marketing/activity', icon: 'Megaphone', permission: 'content:activity:view' },
            { title: '消息触达', path: '/marketing/message', icon: 'Send', permission: 'notify:message:view' }
        ]
    },
    {
        group: '报表系统',
        icon: 'BarChart3',
        items: [
            { title: '报表中心', path: '/report-system', icon: 'BarChart3', permission: 'report:snapshot:view' },
            { title: '权限与账号', path: '/system/permission', icon: 'ShieldCheck', permission: 'system:account:view' },
            { title: '基础配置', path: '/system/config', icon: 'Settings', permission: 'system:dict:view' },
            { title: '系统任务', path: '/system/job', icon: 'Timer', permission: 'system:task:view' },
            { title: '操作日志', path: '/system/log', icon: 'ScrollText', permission: 'system:log:view' }
        ]
    }
];
