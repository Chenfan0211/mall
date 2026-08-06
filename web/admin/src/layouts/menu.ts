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
            { title: '运营驾驶舱', path: '/dashboard', icon: 'LayoutDashboard', permission: 'operation:dashboard' },
            { title: '待办中心', path: '/operation/todo', icon: 'ListTodo', permission: 'operation:todo' },
            { title: '异常中心', path: '/operation/exception', icon: 'TriangleAlert', permission: 'operation:exception' },
            { title: '城市排行', path: '/operation/city-rank', icon: 'Trophy', permission: 'operation:city-rank' }
        ]
    },
    {
        group: '商品与团期',
        icon: 'Package',
        items: [
            { title: '商品中心', path: '/product-sale', icon: 'Package', permission: 'product:product' },
            { title: '团期管理', path: '/product/group-period', icon: 'CalendarDays', permission: 'sale:period' }
        ]
    },
    {
        group: '交易履约',
        icon: 'ClipboardList',
        items: [
            { title: '订单中心', path: '/fulfillment', icon: 'ClipboardList', permission: 'trade:order' },
            { title: '履约跟踪', path: '/fulfillment/track', icon: 'Route', permission: 'trade:fulfillment' },
            { title: '售后中心', path: '/fulfillment/after-sale', icon: 'RotateCcw', permission: 'aftersale:after-sale' },
            { title: '缺货处理', path: '/fulfillment/shortage', icon: 'PackageX', permission: 'trade:stockout' }
        ]
    },
    {
        group: '自提点团长',
        icon: 'Store',
        items: [
            { title: '自提点管理', path: '/station-leader', icon: 'Store', permission: 'station:list' },
            { title: '团长审核', path: '/station/leader-audit', icon: 'UserCheck', permission: 'station:audit' },
            { title: '休假管理', path: '/station/leave', icon: 'CalendarOff', permission: 'station:leave' },
            { title: '签收到店追踪', path: '/station/sign-track', icon: 'MapPinCheck', permission: 'station:sign' },
            { title: '团长评分', path: '/station/leader-score', icon: 'Star', permission: 'station:score' }
        ]
    },
    {
        group: '供应商采购',
        icon: 'Truck',
        items: [
            { title: '供应商管理', path: '/supplier-purchase', icon: 'Truck', permission: 'supplier:profile' },
            { title: '采购协同', path: '/supplier/purchase-order', icon: 'FileText', permission: 'purchase:order' },
            { title: '送货单追踪', path: '/supplier/delivery', icon: 'PackageSearch', permission: 'delivery:order' },
            { title: '供应商售后', path: '/supplier/after-sale', icon: 'Undo2', permission: 'supplier:aftersale' },
            { title: '供应商结算', path: '/supplier/settlement', icon: 'Receipt', permission: 'finance:supplier-settlement' }
        ]
    },
    {
        group: '财务风控',
        icon: 'Wallet',
        items: [
            { title: '分账中心', path: '/finance-risk', icon: 'Wallet', permission: 'finance:split' },
            { title: '分佣中心', path: '/finance/commission', icon: 'Coins', permission: 'finance:commission' },
            { title: '提现审核', path: '/finance/withdraw', icon: 'BadgeDollarSign', permission: 'finance:withdraw' },
            { title: '对账中心', path: '/finance/reconciliation', icon: 'Scale', permission: 'finance:reconciliation' },
            { title: '异常资金', path: '/finance/risk-fund', icon: 'CircleDollarSign', permission: 'finance:risk-fund' },
            { title: '风控规则', path: '/finance/risk-rules', icon: 'ShieldCheck', permission: 'finance:risk-rules' }
        ]
    },
    {
        group: '用户营销',
        icon: 'Users',
        items: [
            { title: '用户中心', path: '/user-marketing', icon: 'Users', permission: 'user:list' },
            { title: '评论中心', path: '/marketing/comment', icon: 'MessageSquare', permission: 'user:comment' },
            { title: '活动运营', path: '/marketing/activity', icon: 'Megaphone', permission: 'content:activity' },
            { title: '消息触达', path: '/marketing/message', icon: 'Send', permission: 'notify:message' }
        ]
    },
    {
        group: '报表系统',
        icon: 'BarChart3',
        items: [
            { title: '报表中心', path: '/report-system', icon: 'BarChart3', permission: 'report:list' },
            { title: '权限与账号', path: '/system/permission', icon: 'ShieldCheck', permission: 'system:account' },
            { title: '基础配置', path: '/system/config', icon: 'Settings', permission: 'system:dict' },
            { title: '系统任务', path: '/system/job', icon: 'Timer', permission: 'system:job' },
            { title: '操作日志', path: '/system/log', icon: 'ScrollText', permission: 'system:log' }
        ]
    }
];
