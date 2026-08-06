// 仓库后台 mock 数据：采购到仓 → 收货入库 → 上架 → 库存 → 出库 → 拣货 → 装车 → 配送 → 回仓 → 流水/日志。
// 均为可读展示数据，联调阶段替换为 @/api/wms 真实接口。
type TagType = 'pri' | 'ok' | 'warn' | 'danger';
export interface StatusMeta { text: string; type: TagType }

// ===== 主管工作台 =====
export interface KpiItem { label: string; value: string; delta: string; up: boolean; icon: string; tone: TagType }
export const supervisorKpis: KpiItem[] = [
    { label: '今日待收货', value: '18', delta: '较昨日 +3', up: true, icon: 'PackageCheck', tone: 'pri' },
    { label: '待上架任务', value: '12', delta: '较昨日 -2', up: false, icon: 'ArrowUpToLine', tone: 'warn' },
    { label: '待拣货波次', value: '6', delta: '进行中 2', up: true, icon: 'ListChecks', tone: 'ok' },
    { label: '缺货待处理', value: '3', delta: '需协调补货', up: false, icon: 'TriangleAlert', tone: 'danger' }
];
// 出库准点率趋势（近 7 天）
export const outboundTrend = {
    days: ['07-29', '07-30', '07-31', '08-01', '08-02', '08-03', '08-04'],
    onTime: [96.2, 97.1, 95.8, 98.0, 97.6, 98.3, 98.6],
    volume: [3120, 3360, 2980, 3540, 3410, 3620, 3820]
};
export interface TodoItem { title: string; desc: string; level: TagType; time: string }
export const supervisorTodos: TodoItem[] = [
    { title: '差异复核：SUP·果园直供送货单 DLV20260805003', desc: '实收 380 / 应收 400，差异 20，待确认', level: 'danger', time: '10 分钟前' },
    { title: '波次 WV20260805002 拣货超时', desc: 'B 线蔬果波次超时 15 分钟，需协调人力', level: 'warn', time: '25 分钟前' },
    { title: '上架待分配库位：有机番茄 120 箱', desc: '暂存区 A 待分配至常温库区', level: 'pri', time: '40 分钟前' }
];

// ===== 采购到仓（采购单到仓协同）=====
export interface PurchaseArrival {
    poNo: string; supplier: string; skuName: string; planQty: number; unit: string;
    planArrive: string; warehouse: string; status: string;
}
export const purchaseStatusMap: Record<string, StatusMeta> = {
    wait_confirm: { text: '待确认', type: 'warn' },
    confirmed: { text: '已确认待到货', type: 'pri' },
    arrived: { text: '已到货', type: 'ok' },
    closed: { text: '已关闭', type: 'danger' }
};
export const purchaseArrivals: PurchaseArrival[] = [
    { poNo: 'PO20260805001', supplier: '果园直供', skuName: '红富士苹果 5kg', planQty: 400, unit: '箱', planArrive: '08-05 14:00', warehouse: '广州中心仓', status: 'wait_confirm' },
    { poNo: 'PO20260805002', supplier: '绿康蔬菜', skuName: '有机番茄 2.5kg', planQty: 300, unit: '箱', planArrive: '08-05 15:30', warehouse: '广州中心仓', status: 'confirmed' },
    { poNo: 'PO20260804011', supplier: '海鲜世家', skuName: '冰鲜大虾 1kg', planQty: 150, unit: '箱', planArrive: '08-05 09:00', warehouse: '广州中心仓', status: 'arrived' },
    { poNo: 'PO20260804009', supplier: '粮油之家', skuName: '东北大米 10kg', planQty: 200, unit: '袋', planArrive: '08-04 16:00', warehouse: '广州中心仓', status: 'closed' }
];

// ===== 收货入库 =====
export interface InboundRow {
    inboundNo: string; sourceNo: string; supplier: string; skuName: string;
    planQty: number; receiveQty: number; warehouse: string; receiveTime: string; status: string;
}
export const inboundStatusMap: Record<string, StatusMeta> = {
    wait_receive: { text: '待收货', type: 'warn' },
    receiving: { text: '收货中', type: 'pri' },
    diff: { text: '差异待确认', type: 'danger' },
    done: { text: '已入库', type: 'ok' }
};
export const inboundRows: InboundRow[] = [
    { inboundNo: 'IN20260805001', sourceNo: 'PO20260805002', supplier: '绿康蔬菜', skuName: '有机番茄 2.5kg', planQty: 300, receiveQty: 0, warehouse: '广州中心仓', receiveTime: '-', status: 'wait_receive' },
    { inboundNo: 'IN20260805002', sourceNo: 'PO20260804011', supplier: '海鲜世家', skuName: '冰鲜大虾 1kg', planQty: 150, receiveQty: 150, warehouse: '广州中心仓', receiveTime: '08-05 09:22', status: 'done' },
    { inboundNo: 'IN20260805003', sourceNo: 'DLV20260805003', supplier: '果园直供', skuName: '红富士苹果 5kg', planQty: 400, receiveQty: 380, warehouse: '广州中心仓', receiveTime: '08-05 10:05', status: 'diff' },
    { inboundNo: 'IN20260804021', sourceNo: 'PO20260804009', supplier: '粮油之家', skuName: '东北大米 10kg', planQty: 200, receiveQty: 120, warehouse: '广州中心仓', receiveTime: '08-05 08:40', status: 'receiving' }
];

// ===== 上架作业 =====
export interface PutawayRow {
    putawayNo: string; inboundNo: string; skuName: string; qty: number;
    fromZone: string; targetZone: string; targetLocation: string; status: string;
}
export const putawayStatusMap: Record<string, StatusMeta> = {
    wait: { text: '待上架', type: 'warn' },
    wait_bind: { text: '待分配库位', type: 'pri' },
    doing: { text: '上架中', type: 'pri' },
    done: { text: '已上架', type: 'ok' }
};
export const putawayRows: PutawayRow[] = [
    { putawayNo: 'UP20260805001', inboundNo: 'IN20260805002', skuName: '冰鲜大虾 1kg', qty: 150, fromZone: '暂存区 A', targetZone: '冷冻库区 C', targetLocation: 'C-02-03', status: 'done' },
    { putawayNo: 'UP20260805002', inboundNo: 'IN20260805003', skuName: '红富士苹果 5kg', qty: 380, fromZone: '暂存区 A', targetZone: '', targetLocation: '', status: 'wait_bind' },
    { putawayNo: 'UP20260804021', inboundNo: 'IN20260804021', skuName: '东北大米 10kg', qty: 120, fromZone: '暂存区 B', targetZone: '常温库区 A', targetLocation: 'A-05-01', status: 'doing' }
];
// 可选库区库位（上架绑定用）
export const zoneOptions = ['常温库区 A', '常温库区 B', '冷藏库区 D', '冷冻库区 C'];
export const locationOptions: Record<string, string[]> = {
    '常温库区 A': ['A-05-01', 'A-05-02', 'A-06-01'],
    '常温库区 B': ['B-01-01', 'B-01-02'],
    '冷藏库区 D': ['D-02-01', 'D-02-02'],
    '冷冻库区 C': ['C-02-03', 'C-03-01']
};

// ===== 库存管理 =====
export interface InventoryRow {
    skuName: string; batchNo: string; zone: string; location: string;
    inStock: number; locked: number; available: number; frozen: number;
}
export const inventoryRows: InventoryRow[] = [
    { skuName: '冰鲜大虾 1kg', batchNo: 'B20260805A', zone: '冷冻库区 C', location: 'C-02-03', inStock: 150, locked: 40, available: 110, frozen: 0 },
    { skuName: '东北大米 10kg', batchNo: 'B20260804C', zone: '常温库区 A', location: 'A-05-01', inStock: 320, locked: 60, available: 258, frozen: 2 },
    { skuName: '有机番茄 2.5kg', batchNo: 'B20260803D', zone: '冷藏库区 D', location: 'D-02-01', inStock: 88, locked: 88, available: 0, frozen: 0 },
    { skuName: '红富士苹果 5kg', batchNo: 'B20260802A', zone: '常温库区 B', location: 'B-01-01', inStock: 210, locked: 30, available: 178, frozen: 2 }
];

// ===== 库存流水 =====
export interface StockFlowRow {
    logNo: string; time: string; skuName: string; changeType: string;
    before: number; change: number; after: number; bizNo: string; operator: string;
}
export const stockFlowRows: StockFlowRow[] = [
    { logNo: 'FLW20260805001', time: '08-05 09:22', skuName: '冰鲜大虾 1kg', changeType: '入库', before: 0, change: 150, after: 150, bizNo: 'IN20260805002', operator: '收货员·陈' },
    { logNo: 'FLW20260805002', time: '08-05 09:40', skuName: '冰鲜大虾 1kg', changeType: '锁定', before: 150, change: -40, after: 110, bizNo: 'WV20260805001', operator: '系统' },
    { logNo: 'FLW20260805003', time: '08-05 10:05', skuName: '红富士苹果 5kg', changeType: '入库', before: 0, change: 380, after: 380, bizNo: 'IN20260805003', operator: '收货员·陈' },
    { logNo: 'FLW20260804099', time: '08-04 18:20', skuName: '东北大米 10kg', changeType: '出库', before: 380, change: -60, after: 320, bizNo: 'OUT20260804012', operator: '系统' }
];

// ===== 出库单据 =====
export interface OutboundRow {
    outboundNo: string; loadingNo: string; line: string; outboundQty: number;
    outboundTime: string; operator: string; status: string;
}
export const outboundStatusMap: Record<string, StatusMeta> = {
    wait: { text: '待出库', type: 'warn' },
    done: { text: '已出库', type: 'ok' }
};
export const outboundRows: OutboundRow[] = [
    { outboundNo: 'OUT20260805001', loadingNo: 'LD20260805001', line: 'A 线·天河', outboundQty: 640, outboundTime: '08-05 06:20', operator: '仓管·李', status: 'done' },
    { outboundNo: 'OUT20260805002', loadingNo: 'LD20260805002', line: 'B 线·越秀', outboundQty: 0, outboundTime: '-', operator: '-', status: 'wait' },
    { outboundNo: 'OUT20260804012', loadingNo: 'LD20260804012', line: 'C 线·海珠', outboundQty: 520, outboundTime: '08-04 18:20', operator: '仓管·李', status: 'done' }
];
// 出库单明细
export interface OutboundItem { skuName: string; qty: number; batchNo: string }
export const outboundItems: Record<string, OutboundItem[]> = {
    OUT20260805001: [
        { skuName: '东北大米 10kg', qty: 240, batchNo: 'B20260804C' },
        { skuName: '红富士苹果 5kg', qty: 200, batchNo: 'B20260802A' },
        { skuName: '冰鲜大虾 1kg', qty: 200, batchNo: 'B20260805A' }
    ],
    OUT20260804012: [
        { skuName: '东北大米 10kg', qty: 320, batchNo: 'B20260804C' },
        { skuName: '有机番茄 2.5kg', qty: 200, batchNo: 'B20260803D' }
    ]
};

// ===== 波次拣货 =====
export interface PickRow {
    pickNo: string; waveNo: string; line: string; picker: string;
    requiredQty: number; actualQty: number; shortageQty: number; status: string;
}
export const pickStatusMap: Record<string, StatusMeta> = {
    wait: { text: '待拣货', type: 'warn' },
    picking: { text: '拣货中', type: 'pri' },
    reinspect: { text: '复检中', type: 'pri' },
    done: { text: '已完成', type: 'ok' },
    shortage: { text: '缺货待处理', type: 'danger' }
};
export const pickRows: PickRow[] = [
    { pickNo: 'PK20260805001', waveNo: 'WV20260805001', line: 'A 线·天河', picker: '拣货员·王', requiredQty: 640, actualQty: 640, shortageQty: 0, status: 'done' },
    { pickNo: 'PK20260805002', waveNo: 'WV20260805002', line: 'B 线·越秀', picker: '拣货员·赵', requiredQty: 580, actualQty: 420, shortageQty: 0, status: 'picking' },
    { pickNo: 'PK20260805003', waveNo: 'WV20260805003', line: 'C 线·海珠', picker: '拣货员·孙', requiredQty: 500, actualQty: 480, shortageQty: 20, status: 'shortage' }
];

// ===== 装车出库 =====
export interface LoadingRow {
    loadingNo: string; waveNo: string; line: string; driver: string;
    requiredQty: number; actualQty: number; loadTime: string; status: string;
}
export const loadingStatusMap: Record<string, StatusMeta> = {
    wait_load: { text: '待装车', type: 'warn' },
    loading: { text: '装车中', type: 'pri' },
    loaded: { text: '已装车待发', type: 'pri' },
    outbound: { text: '已发车出库', type: 'ok' }
};
export const loadingRows: LoadingRow[] = [
    { loadingNo: 'LD20260805001', waveNo: 'WV20260805001', line: 'A 线·天河', driver: '司机·周', requiredQty: 640, actualQty: 640, loadTime: '08-05 06:10', status: 'outbound' },
    { loadingNo: 'LD20260805002', waveNo: 'WV20260805002', line: 'B 线·越秀', driver: '司机·吴', requiredQty: 580, actualQty: 0, loadTime: '-', status: 'wait_load' },
    { loadingNo: 'LD20260805003', waveNo: 'WV20260805003', line: 'C 线·海珠', driver: '司机·郑', requiredQty: 480, actualQty: 480, loadTime: '08-05 06:30', status: 'loaded' }
];

// ===== 配送线路 =====
export interface DeliveryRow {
    deliveryNo: string; line: string; driver: string; deliveryDate: string;
    stationCount: number; signedCount: number; status: string;
}
export const deliveryStatusMap: Record<string, StatusMeta> = {
    wait: { text: '待配送', type: 'warn' },
    delivering: { text: '配送中', type: 'pri' },
    done: { text: '已完成', type: 'ok' }
};
export const deliveryRows: DeliveryRow[] = [
    { deliveryNo: 'DL20260805001', line: 'A 线·天河', driver: '司机·周', deliveryDate: '08-05', stationCount: 12, signedCount: 12, status: 'done' },
    { deliveryNo: 'DL20260805002', line: 'C 线·海珠', driver: '司机·郑', deliveryDate: '08-05', stationCount: 10, signedCount: 6, status: 'delivering' },
    { deliveryNo: 'DL20260805003', line: 'B 线·越秀', driver: '司机·吴', deliveryDate: '08-05', stationCount: 8, signedCount: 0, status: 'wait' }
];

// ===== 回仓处理 =====
export interface ReturnRow {
    returnNo: string; deliveryNo: string; station: string; skuName: string;
    returnQty: number; reason: string; driver: string; status: string;
}
export const returnStatusMap: Record<string, StatusMeta> = {
    wait_confirm: { text: '待主管确认', type: 'warn' },
    confirmed: { text: '已确认回仓', type: 'ok' },
    closed: { text: '已关闭', type: 'danger' }
};
export const returnRows: ReturnRow[] = [
    { returnNo: 'RT20260805001', deliveryNo: 'DL20260805001', station: '天河·华景自提点', skuName: '有机番茄 2.5kg', returnQty: 6, reason: '自提点拒收（破损）', driver: '司机·周', status: 'wait_confirm' },
    { returnNo: 'RT20260805002', deliveryNo: 'DL20260805002', station: '海珠·江南自提点', skuName: '冰鲜大虾 1kg', returnQty: 3, reason: '冷链温度异常', driver: '司机·郑', status: 'confirmed' }
];

// ===== 基础数据 =====
export interface WarehouseRow { code: string; name: string; city: string; type: string; manager: string; status: string }
export const warehouses: WarehouseRow[] = [
    { code: 'WH-GZ01', name: '广州中心仓', city: '广州', type: '中心仓', manager: '仓库主管·李', status: '启用' },
    { code: 'WH-GZ02', name: '广州冷链仓', city: '广州', type: '冷链仓', manager: '仓库主管·陈', status: '启用' }
];
export interface ZoneRow { code: string; name: string; type: string; status: string }
export const zones: ZoneRow[] = [
    { code: 'Z-A', name: '常温库区 A', type: '常温', status: '启用' },
    { code: 'Z-C', name: '冷冻库区 C', type: '冷冻', status: '启用' },
    { code: 'Z-D', name: '冷藏库区 D', type: '冷藏', status: '启用' }
];
export interface LineRow { code: string; name: string; driver: string; status: string }
export const lines: LineRow[] = [
    { code: 'LN-A', name: 'A 线·天河', driver: '司机·周', status: '启用' },
    { code: 'LN-B', name: 'B 线·越秀', driver: '司机·吴', status: '启用' },
    { code: 'LN-C', name: 'C 线·海珠', driver: '司机·郑', status: '启用' }
];
export interface DriverRow { driverNo: string; name: string; mobile: string; vehicleNo: string; status: string }
export const drivers: DriverRow[] = [
    { driverNo: 'DR001', name: '周师傅', mobile: '138****1001', vehicleNo: '粤A·D1234', status: '在岗' },
    { driverNo: 'DR002', name: '吴师傅', mobile: '138****1002', vehicleNo: '粤A·D5678', status: '在岗' },
    { driverNo: 'DR003', name: '郑师傅', mobile: '138****1003', vehicleNo: '粤A·D9012', status: '休假' }
];

// ===== 操作日志 =====
export interface WmsLogRow {
    time: string; operator: string; role: string; module: string; action: string; bizNo: string; result: string;
}
export const logResultMap: Record<string, StatusMeta> = {
    success: { text: '成功', type: 'ok' },
    fail: { text: '失败', type: 'danger' }
};
export const wmsLogs: WmsLogRow[] = [
    { time: '08-05 10:05:12', operator: '收货员·陈', role: '收货员', module: '收货入库', action: '确认差异收货', bizNo: 'IN20260805003', result: 'success' },
    { time: '08-05 06:20:44', operator: '仓管·李', role: '仓库主管', action: '确认出库', module: '出库单据', bizNo: 'OUT20260805001', result: 'success' },
    { time: '08-05 06:10:03', operator: '司机·周', role: '司机', module: '装车出库', action: '装车发车', bizNo: 'LD20260805001', result: 'success' },
    { time: '08-05 09:41:20', operator: '仓管·李', role: '仓库主管', module: '库存管理', action: '库存冻结调整', bizNo: 'FRZ20260805001', result: 'success' }
];
