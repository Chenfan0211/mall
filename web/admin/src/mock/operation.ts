// 运营中心假数据（驾驶舱 / 待办 / 异常 / 城市排行）

export interface KpiItem {
    label: string;
    value: string;
    delta: string;
    icon: string;
    color: 'pri' | 'ok' | 'warn' | 'danger';
    trend?: 'up' | 'down' | '';
}

export const dashboardKpis: KpiItem[] = [
    { label: '今日 GMV', value: '¥42.6万', delta: '<span>环比昨日</span> +12.4%', icon: 'TrendingUp', color: 'pri', trend: 'up' },
    { label: '今日订单', value: '1,284', delta: '<span>环比昨日</span> +8.1%', icon: 'ClipboardList', color: 'ok', trend: 'up' },
    { label: '退款率', value: '1.3%', delta: '<span>环比昨日</span> -0.4%', icon: 'RotateCcw', color: 'warn', trend: 'down' },
    { label: '待处理异常', value: '17', delta: '<span>其中 P0</span> 3 项', icon: 'TriangleAlert', color: 'danger', trend: '' }
];

export const gmvTrend = {
    days: ['7/2', '7/3', '7/4', '7/5', '7/6', '7/7', '7/8'],
    gmv: [32, 38, 30, 42, 40, 44, 43],
    orders: [980, 1120, 940, 1260, 1180, 1305, 1284]
};

export interface TodoRow {
    todoNo: string;
    type: string;
    title: string;
    source: string;
    role: string;
    priority: 'P0' | 'P1' | 'P2';
    due: string;
    status: 'pending' | 'processing' | 'timeout';
}

export const todos: TodoRow[] = [
    { todoNo: 'TODO20260708001', type: '售后审核', title: '土鸡蛋破损退款待审核', source: 'AS20260708012', role: '售后专员', priority: 'P0', due: '07-08 18:00', status: 'timeout' },
    { todoNo: 'TODO20260708002', type: '提现审核', title: '幸福里自提点提现 ¥2,300', source: 'WD20260708003', role: '财务', priority: 'P1', due: '07-09 12:00', status: 'pending' },
    { todoNo: 'TODO20260708003', type: '商品审核', title: '本地番茄 上架审核', source: 'PRD20260708045', role: '商品运营', priority: 'P2', due: '07-09 18:00', status: 'processing' },
    { todoNo: 'TODO20260708004', type: '团长审核', title: '翠湖花园点 团长入驻申请', source: 'LDR20260708009', role: '拓展', priority: 'P1', due: '07-10 10:00', status: 'pending' },
    { todoNo: 'TODO20260708005', type: '采购审核', title: '冷鲜猪肉 超期采购单审核', source: 'PO20260708021', role: '采购', priority: 'P0', due: '07-08 20:00', status: 'pending' }
];

export interface ExceptionRow {
    exceptionNo: string;
    title: string;
    module: string;
    priority: 'P0' | 'P1' | 'P2';
    owner: string;
    createTime: string;
    status: 'open' | 'processing' | 'closed';
}

export const exceptions: ExceptionRow[] = [
    { exceptionNo: 'EX20260708001', title: '冷鲜猪肉库存告急，预计 2 天断货', module: '库存', priority: 'P0', owner: '采购', createTime: '07-08 09:12', status: 'open' },
    { exceptionNo: 'EX20260708002', title: '土鸡蛋批量破损，涉及 12 单', module: '履约', priority: 'P0', owner: '仓配', createTime: '07-08 08:40', status: 'processing' },
    { exceptionNo: 'EX20260708003', title: '提现转账失败，通道超时', module: '资金', priority: 'P1', owner: '财务', createTime: '07-07 21:05', status: 'open' },
    { exceptionNo: 'EX20260708004', title: '阳光社区点评分连续低于 4.0', module: '评价', priority: 'P2', owner: '运营', createTime: '07-07 16:30', status: 'processing' },
    { exceptionNo: 'EX20260708005', title: '大白菜采购到货差异 -15 箱', module: '采购', priority: 'P1', owner: '采购', createTime: '07-07 14:18', status: 'closed' }
];

export interface CityRow {
    rank: number;
    city: string;
    gmv: string;
    orders: number;
    refundRate: string;
    shortageRate: string;
    fulfillRate: number;
    move: number;
}

export const cityRank: CityRow[] = [
    { rank: 1, city: '杭州', gmv: '¥128.4万', orders: 4210, refundRate: '1.1%', shortageRate: '0.8%', fulfillRate: 98, move: 0 },
    { rank: 2, city: '宁波', gmv: '¥96.2万', orders: 3180, refundRate: '1.4%', shortageRate: '1.2%', fulfillRate: 96, move: 1 },
    { rank: 3, city: '苏州', gmv: '¥88.7万', orders: 2960, refundRate: '1.2%', shortageRate: '1.0%', fulfillRate: 97, move: -1 },
    { rank: 4, city: '南京', gmv: '¥72.5万', orders: 2410, refundRate: '1.8%', shortageRate: '1.6%', fulfillRate: 94, move: 2 },
    { rank: 5, city: '温州', gmv: '¥61.3万', orders: 2050, refundRate: '2.1%', shortageRate: '1.9%', fulfillRate: 92, move: -1 },
    { rank: 6, city: '无锡', gmv: '¥54.8万', orders: 1820, refundRate: '1.6%', shortageRate: '1.3%', fulfillRate: 95, move: 0 }
];
