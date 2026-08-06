// 供应商与采购假数据

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
type Meta = { text: string; type: TagType };

// ===== 供应商 =====
export interface SupplierRow {
    supplierNo: string;
    name: string;
    contact: string;
    category: string;
    productCount: number;
    orderCount: number;
    settleStatus: string;
    score: number;
    risk: '' | 'warn' | 'block';
    status: 'on' | 'frozen';
    license: string;
    contractNo: string;
    contractExpiry: string;
    deposit: string;
    rebate: string;
}
export const supplierStatusMap: Record<string, Meta> = {
    on: { text: '合作中', type: 'ok' },
    frozen: { text: '已冻结', type: 'danger' }
};
export const riskMap: Record<string, Meta> = {
    '': { text: '正常', type: 'ok' },
    warn: { text: '需改进', type: 'warn' },
    block: { text: '不可用', type: 'danger' }
};
export const suppliers: SupplierRow[] = [
    { supplierNo: 'SUP001', name: '绿源果蔬', contact: '陈总 138****1100', category: '蔬菜', productCount: 42, orderCount: 128, settleStatus: '正常', score: 4.8, risk: '', status: 'on', license: '91330100XXXX001', contractNo: 'HT2026001', contractExpiry: '2026-12-31', deposit: '50,000.00', rebate: '3%' },
    { supplierNo: 'SUP002', name: '农家优选', contact: '李经理 139****2200', category: '蛋品', productCount: 18, orderCount: 96, settleStatus: '正常', score: 4.6, risk: '', status: 'on', license: '91330100XXXX002', contractNo: 'HT2026002', contractExpiry: '2026-10-15', deposit: '30,000.00', rebate: '2.5%' },
    { supplierNo: 'SUP003', name: '双汇冷鲜', contact: '王主管 137****3300', category: '肉禽', productCount: 26, orderCount: 74, settleStatus: '待结算', score: 4.2, risk: 'warn', status: 'on', license: '91330100XXXX003', contractNo: 'HT2026003', contractExpiry: '2026-08-01', deposit: '80,000.00', rebate: '4%' },
    { supplierNo: 'SUP004', name: '鲜果直供', contact: '赵老板 135****4400', category: '水果', productCount: 12, orderCount: 30, settleStatus: '异常', score: 3.5, risk: 'block', status: 'frozen', license: '91330100XXXX004', contractNo: 'HT2025088', contractExpiry: '2026-07-05', deposit: '20,000.00', rebate: '3%' }
];

// ===== 采购协同 =====
export interface PurchaseRow {
    purchaseNo: string;
    period: string;
    product: string;
    qty: number;
    price: string;
    supplier: string;
    source: string;
    status: 'pending' | 'confirmed' | 'received' | 'closed';
    auditStatus: 'wait' | 'passed' | 'rejected';
    deliveryDate: string;
}
export const purchaseStatusMap: Record<string, Meta> = {
    pending: { text: '待确认', type: 'warn' },
    confirmed: { text: '已确认', type: 'pri' },
    received: { text: '已收货', type: 'ok' },
    closed: { text: '已关闭', type: 'danger' }
};
export const auditMap: Record<string, Meta> = {
    wait: { text: '待审核', type: 'warn' },
    passed: { text: '已通过', type: 'ok' },
    rejected: { text: '已退回', type: 'danger' }
};
export const purchases: PurchaseRow[] = [
    { purchaseNo: 'PO20260708021', period: '7月9日 杭州晚市团', product: '冷鲜猪后腿肉', qty: 200, price: '18.50', supplier: '双汇冷鲜', source: '系统生成', status: 'pending', auditStatus: 'wait', deliveryDate: '07-09' },
    { purchaseNo: 'PO20260708018', period: '7月9日 杭州晚市团', product: '散养土鸡蛋', qty: 300, price: '12.80', supplier: '农家优选', source: '系统生成', status: 'confirmed', auditStatus: 'passed', deliveryDate: '07-09' },
    { purchaseNo: 'PO20260708012', period: '7月9日 杭州晚市团', product: '有机上海青', qty: 500, price: '1.60', supplier: '绿源果蔬', source: '运营创建', status: 'received', auditStatus: 'passed', deliveryDate: '07-09' },
    { purchaseNo: 'PO20260707033', period: '7月8日 杭州晚市团', product: '烟台红富士苹果', qty: 150, price: '4.20', supplier: '鲜果直供', source: '采购员创建', status: 'closed', auditStatus: 'rejected', deliveryDate: '07-08' }
];

// ===== 送货单追踪 =====
export interface DeliveryRow {
    deliveryNo: string;
    purchaseNo: string;
    supplier: string;
    product: string;
    sendQty: number;
    expectDate: string;
    arriveDate: string;
    inQty: number;
    diffQty: number;
    inStatus: 'wait' | 'partial' | 'done';
    hasException: boolean;
}
export const inStatusMap: Record<string, Meta> = {
    wait: { text: '待入库', type: 'warn' },
    partial: { text: '部分入库', type: 'pri' },
    done: { text: '已入库', type: 'ok' }
};
export const deliveries: DeliveryRow[] = [
    { deliveryNo: 'DO20260709001', purchaseNo: 'PO20260708018', supplier: '农家优选', product: '散养土鸡蛋', sendQty: 300, expectDate: '07-09 06:00', arriveDate: '07-09 05:48', inQty: 300, diffQty: 0, inStatus: 'done', hasException: false },
    { deliveryNo: 'DO20260709002', purchaseNo: 'PO20260708012', supplier: '绿源果蔬', product: '有机上海青', sendQty: 500, expectDate: '07-09 06:30', arriveDate: '07-09 06:20', inQty: 485, diffQty: -15, inStatus: 'done', hasException: true },
    { deliveryNo: 'DO20260709003', purchaseNo: 'PO20260708021', supplier: '双汇冷鲜', product: '冷鲜猪后腿肉', sendQty: 200, expectDate: '07-09 07:00', arriveDate: '', inQty: 0, diffQty: 0, inStatus: 'wait', hasException: false }
];

// ===== 供应商售后 =====
export interface SupAfterSaleRow {
    afsNo: string;
    supplier: string;
    product: string;
    type: string;
    duty: string;
    returnQty: number;
    claimAmount: string;
    settleStatus: 'wait' | 'settled';
    status: 'pending' | 'confirmed' | 'claimed';
}
export const supAfsStatusMap: Record<string, Meta> = {
    pending: { text: '待确认', type: 'warn' },
    confirmed: { text: '已退供确认', type: 'pri' },
    claimed: { text: '已生成索赔', type: 'ok' }
};
export const supAfterSales: SupAfterSaleRow[] = [
    { afsNo: 'SAS20260708005', supplier: '双汇冷鲜', product: '冷鲜猪后腿肉', type: '质量问题', duty: '供应商', returnQty: 4, claimAmount: '102.40', settleStatus: 'wait', status: 'pending' },
    { afsNo: 'SAS20260708002', supplier: '鲜果直供', product: '烟台红富士苹果', type: '与描述不符', duty: '供应商', returnQty: 8, claimAmount: '33.60', settleStatus: 'wait', status: 'confirmed' },
    { afsNo: 'SAS20260707011', supplier: '绿源果蔬', product: '有机上海青', type: '到货差异', duty: '供应商', returnQty: 15, claimAmount: '24.00', settleStatus: 'settled', status: 'claimed' }
];

// ===== 供应商结算 =====
export interface SettlementRow {
    settleNo: string;
    supplier: string;
    period: string;
    inAmount: string;
    rebateDeduct: string;
    shortageDeduct: string;
    afsDeduct: string;
    claimDeduct: string;
    finalAmount: string;
    status: 'wait' | 'confirmed' | 'paid';
}
export const settleStatusMap: Record<string, Meta> = {
    wait: { text: '待确认', type: 'warn' },
    confirmed: { text: '已确认', type: 'pri' },
    paid: { text: '已结算', type: 'ok' }
};
export const settlements: SettlementRow[] = [
    { settleNo: 'ST20260701001', supplier: '绿源果蔬', period: '2026-06', inAmount: '86,400.00', rebateDeduct: '2,592.00', shortageDeduct: '320.00', afsDeduct: '480.00', claimDeduct: '0.00', finalAmount: '83,008.00', status: 'wait' },
    { settleNo: 'ST20260701002', supplier: '农家优选', period: '2026-06', inAmount: '52,300.00', rebateDeduct: '1,307.50', shortageDeduct: '0.00', afsDeduct: '150.00', claimDeduct: '0.00', finalAmount: '50,842.50', status: 'confirmed' },
    { settleNo: 'ST20260601003', supplier: '双汇冷鲜', period: '2026-05', inAmount: '74,800.00', rebateDeduct: '2,992.00', shortageDeduct: '640.00', afsDeduct: '820.00', claimDeduct: '410.00', finalAmount: '69,938.00', status: 'paid' }
];
