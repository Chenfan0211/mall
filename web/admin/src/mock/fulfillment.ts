// 交易履约假数据（订单 / 售后 / 履约跟踪 / 缺货）

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
type Meta = { text: string; type: TagType };

// ===== 订单 =====
export interface OrderItem {
    productName: string;
    spec: string;
    qty: number;
    amount: string;
    fulfillStatus: 'pending' | 'outbound' | 'delivering' | 'wait_pickup' | 'picked';
}
export interface OrderRow {
    orderNo: string;
    period: string;
    user: string;
    mobile: string;
    station: string;
    amount: string;
    payTime: string;
    status: 'unpaid' | 'paid' | 'picking' | 'delivering' | 'wait_pickup' | 'done' | 'canceled';
    items: OrderItem[];
    afterSale?: string;
}

export const orderStatusMap: Record<string, Meta> = {
    unpaid: { text: '待付款', type: 'warn' },
    paid: { text: '已支付', type: 'ok' },
    picking: { text: '拣货中', type: 'warn' },
    delivering: { text: '配送中', type: 'pri' },
    wait_pickup: { text: '待自提', type: 'pri' },
    done: { text: '已完成', type: 'ok' },
    canceled: { text: '已取消', type: 'danger' }
};
export const itemFulfillMap: Record<string, Meta> = {
    pending: { text: '待履约', type: 'warn' },
    outbound: { text: '待出库', type: 'pri' },
    delivering: { text: '配送中', type: 'pri' },
    wait_pickup: { text: '待自提', type: 'ok' },
    picked: { text: '已自提', type: 'ok' }
};

export const orders: OrderRow[] = [
    { orderNo: 'ORD20260709001', period: '7月9日 杭州晚市团', user: '王**', mobile: '138****2011', station: '幸福里自提点', amount: '86.50', payTime: '07-08 20:14', status: 'paid', items: [
        { productName: '散养土鸡蛋', spec: '10枚/盒', qty: 2, amount: '37.60', fulfillStatus: 'outbound' },
        { productName: '有机上海青', spec: '400g/份', qty: 3, amount: '8.40', fulfillStatus: 'outbound' }
    ] },
    { orderNo: 'ORD20260709002', period: '7月9日 杭州晚市团', user: '李**', mobile: '139****8830', station: '阳光社区点', amount: '142.00', payTime: '07-08 20:32', status: 'picking', items: [
        { productName: '冷鲜猪后腿肉', spec: '500g/份', qty: 4, amount: '102.40', fulfillStatus: 'delivering' }
    ] },
    { orderNo: 'ORD20260709003', period: '7月9日 杭州晚市团', user: '张**', mobile: '137****1265', station: '幸福里自提点', amount: '58.80', payTime: '07-08 21:05', status: 'delivering', items: [
        { productName: '散养土鸡蛋', spec: '10枚/盒', qty: 3, amount: '56.40', fulfillStatus: 'wait_pickup' }
    ], afterSale: '退款中' },
    { orderNo: 'ORD20260709004', period: '7月9日 杭州晚市团', user: '陈**', mobile: '135****7788', station: '翠湖花园点', amount: '33.20', payTime: '07-08 21:40', status: 'wait_pickup', items: [
        { productName: '有机上海青', spec: '400g/份', qty: 5, amount: '14.00', fulfillStatus: 'wait_pickup' }
    ] },
    { orderNo: 'ORD20260709005', period: '7月9日 杭州晚市团', user: '赵**', mobile: '136****4402', station: '阳光社区点', amount: '215.60', payTime: '07-08 22:01', status: 'canceled', items: [
        { productName: '冷鲜猪后腿肉', spec: '500g/份', qty: 8, amount: '204.80', fulfillStatus: 'pending' }
    ], afterSale: '已退款' },
    { orderNo: 'ORD20260709006', period: '7月9日 杭州晚市团', user: '孙**', mobile: '133****9011', station: '幸福里自提点', amount: '77.00', payTime: '07-08 19:50', status: 'done', items: [
        { productName: '散养土鸡蛋', spec: '10枚/盒', qty: 4, amount: '75.20', fulfillStatus: 'picked' }
    ] }
];

// ===== 售后 =====
export interface AfterSaleRow {
    afsNo: string;
    orderNo: string;
    product: string;
    user: string;
    type: 'refund' | 'return_refund' | 'reship';
    reason: string;
    amount: string;
    duty: '' | 'supplier' | 'warehouse' | 'driver' | 'station' | 'platform';
    status: 'pending' | 'refunding' | 'refunded' | 'refund_failed' | 'closed';
}
export const afsTypeMap: Record<string, string> = { refund: '仅退款', return_refund: '退货退款', reship: '补货' };
export const dutyMap: Record<string, string> = { '': '未认定', supplier: '供应商', warehouse: '仓库', driver: '司机', station: '自提点', platform: '平台' };
export const afsStatusMap: Record<string, Meta> = {
    pending: { text: '待审核', type: 'warn' },
    refunding: { text: '退款中', type: 'pri' },
    refunded: { text: '已退款', type: 'ok' },
    refund_failed: { text: '退款失败', type: 'danger' },
    closed: { text: '已关闭', type: 'pri' }
};

export const afterSales: AfterSaleRow[] = [
    { afsNo: 'AS20260708012', orderNo: 'ORD20260707020', product: '散养土鸡蛋 ×2', user: '王**', type: 'refund', reason: '鸡蛋破损', amount: '37.60', duty: '', status: 'pending' },
    { afsNo: 'AS20260708009', orderNo: 'ORD20260707015', product: '冷鲜猪后腿肉 ×1', user: '李**', type: 'return_refund', reason: '肉质不新鲜', amount: '25.60', duty: 'supplier', status: 'refunding' },
    { afsNo: 'AS20260708003', orderNo: 'ORD20260707008', product: '有机上海青 ×3', user: '张**', type: 'refund', reason: '缺货未送达', amount: '8.40', duty: 'warehouse', status: 'refund_failed' },
    { afsNo: 'AS20260707021', orderNo: 'ORD20260706011', product: '烟台红富士苹果 ×2', user: '陈**', type: 'refund', reason: '与描述不符', amount: '11.00', duty: 'platform', status: 'refunded' },
    { afsNo: 'AS20260707018', orderNo: 'ORD20260706005', product: '散养土鸡蛋 ×1', user: '赵**', type: 'reship', reason: '少发一盒', amount: '0.00', duty: 'driver', status: 'closed' }
];

// ===== 履约跟踪（按团期节点）=====
export interface FulfillNode {
    node: string;
    icon: string;
    status: 'done' | 'doing' | 'wait';
    detail: string;
    time: string;
}
export const fulfillTracks: { period: string; nodes: FulfillNode[] }[] = [
    { period: '7月9日 杭州晚市团', nodes: [
        { node: '采购到仓', icon: 'Truck', status: 'done', detail: '3 家供应商已到货', time: '07-09 06:20' },
        { node: '仓库出库', icon: 'PackageCheck', status: 'done', detail: '24 单已装车出库', time: '07-09 08:15' },
        { node: '司机配送', icon: 'Navigation', status: 'doing', detail: '2 条线路配送中', time: '07-09 09:00' },
        { node: '自提点签收', icon: 'MapPin', status: 'wait', detail: '待司机送达签到', time: '' }
    ] },
    { period: '7月10日 宁波日市团', nodes: [
        { node: '采购到仓', icon: 'Truck', status: 'doing', detail: '1 家供应商待到货', time: '07-10 05:40' },
        { node: '仓库出库', icon: 'PackageCheck', status: 'wait', detail: '等待到货完成', time: '' },
        { node: '司机配送', icon: 'Navigation', status: 'wait', detail: '', time: '' },
        { node: '自提点签收', icon: 'MapPin', status: 'wait', detail: '', time: '' }
    ] }
];

// ===== 缺货 =====
export interface ShortageRow {
    shortageNo: string;
    period: string;
    product: string;
    affectedStations: number;
    shortQty: number;
    reason: string;
    status: 'pending' | 'handling' | 'done';
}
export const shortageStatusMap: Record<string, Meta> = {
    pending: { text: '待处理', type: 'danger' },
    handling: { text: '处理中', type: 'warn' },
    done: { text: '已处理', type: 'ok' }
};
export const shortages: ShortageRow[] = [
    { shortageNo: 'SO20260709001', period: '7月9日 杭州晚市团', product: '冷鲜猪后腿肉', affectedStations: 3, shortQty: 12, reason: '采购到货不足', status: 'pending' },
    { shortageNo: 'SO20260709002', period: '7月9日 杭州晚市团', product: '散养土鸡蛋', affectedStations: 1, shortQty: 4, reason: '拣货破损', status: 'handling' },
    { shortageNo: 'SO20260708005', period: '7月8日 杭州晚市团', product: '烟台红富士苹果', affectedStations: 2, shortQty: 8, reason: '供应商缺货', status: 'done' }
];
