import { request } from '@/utils/request';
import { USE_MOCK, mockDelay } from '@/mock';

export interface OperationTodoCard {
    id: number;
    todoNo: string;
    title: string;
    priority: number;
    processRoleCode: string;
    status: number;
    dueTime?: string;
}

export interface OperationExceptionCard {
    id: number;
    exceptionNo: string;
    title: string;
    priority: number;
    sourceModule: string;
    status: number;
    description?: string;
}

export interface OperationDashboardSummary {
    pendingTodoCount: number;
    processingTodoCount: number;
    timeoutTodoCount: number;
    highPriorityTodoCount: number;
    pendingExceptionCount: number;
    processingExceptionCount: number;
    highPriorityExceptionCount: number;
    closedExceptionCount: number;
    urgentTodos: OperationTodoCard[];
    warningExceptions: OperationExceptionCard[];
}

export interface PageResult<T> {
    total: number;
    list: T[];
}

export interface OperationTodoQuery {
    pageNum?: number;
    pageSize?: number;
    todoType?: number;
    priority?: number;
    status?: number;
    sourceBizType?: string;
    processAccountId?: number;
    cityId?: number;
    supplierId?: number;
    warehouseId?: number;
}

export interface TodoDTO {
    id: number;
    todoNo: string;
    todoType?: number;
    sourceBizType?: string;
    sourceBizNo?: string;
    title: string;
    priority: number;
    processRoleCode: string;
    processAccountId?: number;
    cityId?: number;
    supplierId?: number;
    warehouseId?: number;
    status: number;
    dueTime?: string;
    createTime?: string;
}

export interface ProductDTO {
    id: number;
    productNo: string;
    productName: string;
    frontCategoryId?: number;
    statCategoryId?: number;
    supplierId: number;
    auditStatus: number;
    saleStatus: number;
    cityId: number;
    mainImageUrl?: string;
    imageJson?: string;
    createTime?: string;
}

export interface PublishPeriodDTO {
    id: number;
    periodNo: string;
    periodName: string;
    regionId?: number;
    cityId: number;
    warehouseId: number;
    saleStartTime?: string;
    saleEndTime?: string;
    actualCutoffTime?: string;
    deliveryDate?: string;
    stockMode?: number;
    status: number;
    publishTime?: string;
    createTime?: string;
}

export interface CategoryDTO {
    id: number;
    parentId?: number;
    categoryCode: string;
    categoryName: string;
    categoryType: number;
    imageUrl?: string;
    sortNo: number;
    status: number;
    children?: CategoryDTO[];
}

export interface OrderDTO {
    id: number;
    orderNo: string;
    userId?: number;
    regionId?: number;
    cityId?: number;
    stationId: number;
    leaderId?: number;
    pickupName?: string;
    pickupMobile?: string;
    tradeStatus: number;
    payStatus: number;
    fulfillStatus: number;
    totalAmount?: string;
    payAmount?: string;
    expireTime?: string;
    payTime?: string;
    completeTime?: string;
    cancelReason?: string;
    createTime?: string;
}

export interface FulfillmentTrackDTO {
    id: number;
    trackNo: string;
    orderId: number;
    orderItemId?: number;
    nodeType: number;
    nodeName: string;
    bizNo?: string;
    status: number;
    remark?: string;
    createTime?: string;
}

export interface AfterSaleDTO {
    id: number;
    afterSaleNo: string;
    orderId: number;
    orderNo: string;
    userId: number;
    cityId?: number;
    stationId: number;
    afterSaleType: number;
    status: number;
    applyReason?: string;
    refundAmount: string;
    responsibilityType?: number;
    createTime?: string;
}

export interface StockoutDTO {
    id: number;
    stockoutNo: string;
    periodId: number;
    orderId: number;
    orderItemId?: number;
    skuId?: number;
    warehouseId?: number;
    stationId?: number;
    shortageQty: number;
    handledQty?: number;
    reason?: string;
    status: number;
    createTime?: string;
}

export interface ExceptionRecordDTO {
    id: number;
    exceptionNo: string;
    title: string;
    priority: number;
    exceptionType?: number;
    sourceModule: string;
    ownerAccountId?: number;
    status: number;
    description?: string;
    createTime?: string;
}

export interface StationDTO {
    id: number;
    stationNo: string;
    stationName: string;
    cityId: number;
    address: string;
    contactName: string;
    contactMobile: string;
    businessHours: string;
    status: number;
}

export interface LeaderDTO {
    id: number;
    leaderNo: string;
    leaderName: string;
    stationId?: number;
    status: number;
}

export interface StationLeaveDTO {
    id: number;
    leaveNo: string;
    stationId: number;
    leaderId: number;
    status: number;
}

export interface SupplierProfileDTO {
    id: number;
    supplierNo: string;
    supplierName: string;
    cityId?: number;
    status: number;
    auditStatus: number;
    depositRequiredAmount?: number;
    remark?: string;
    createTime?: string;
}

export interface PurchaseOrderDTO {
    id: number;
    purchaseNo: string;
    sourceType?: number;
    periodId?: number;
    supplierId: number;
    warehouseId: number;
    cityId: number;
    deliveryDate?: string;
    purchaseStatus: number;
    auditStatus: number;
    createReason?: string;
    expectedArrivalTime?: string;
    createTime?: string;
}

export interface DeliveryOrderDTO {
    id: number;
    deliveryNo: string;
    supplierId: number;
    purchaseId?: number;
    purchaseNo?: string;
    warehouseId: number;
    expectedArrivalTime?: string;
    contactName?: string;
    contactMobile?: string;
    vehicleNo?: string;
    status: number;
    createTime?: string;
}

export interface WithdrawApplyDTO {
    id: number;
    withdrawNo: string;
    accountId: number;
    subjectType: number;
    subjectId: number;
    withdrawAmount: string;
    receiveAccountName?: string;
    receiveAccountNo?: string;
    auditStatus: number;
    payStatus: number;
    auditRemark?: string;
    auditTime?: string;
    createTime?: string;
}

export interface CommissionDTO {
    id: number;
    commissionNo: string;
    orderId: number;
    orderItemId?: number;
    subjectType: number;
    subjectId?: number;
    supplierId?: number;
    stationId?: number;
    commissionAmount: string;
    status: number;
    createTime?: string;
}

export interface FinanceAccountFlowDTO {
    id: number;
    flowNo: string;
    accountId: number;
    amount: string;
    flowType: number;
    bizType: string;
    bizNo: string;
    createTime?: string;
}

export interface FinanceAccountDTO {
    id: number;
    accountNo: string;
    subjectType: number;
    subjectId: number;
    availableAmount: string;
    frozenAmount: string;
    depositAmount: string;
    status: number;
}

// ===== 运营驾驶舱切片：假数据 / 真实接口切换（USE_MOCK 关闭即走后端）=====

// 驾驶舱趋势与金额型 KPI（GMV/订单/退款率/近7日趋势）。
// ⚠️ 后端缺口：该数据属报表域，mall-operation/summary 不提供，需 mall-report 提供统计接口后接入。
export interface DashboardTrend {
    gmvToday: string;
    gmvDelta: string;
    ordersToday: string;
    ordersDelta: string;
    refundRate: string;
    refundDelta: string;
    days: string[];
    gmv: number[];
    orders: number[];
}

const mockDashboardTrend: DashboardTrend = {
    gmvToday: '¥42.6万', gmvDelta: '+12.4%',
    ordersToday: '1,284', ordersDelta: '+8.1%',
    refundRate: '1.3%', refundDelta: '-0.4%',
    days: ['7/2', '7/3', '7/4', '7/5', '7/6', '7/7', '7/8'],
    gmv: [32, 38, 30, 42, 40, 44, 43],
    orders: [980, 1120, 940, 1260, 1180, 1305, 1284]
};

const mockDashboardSummary: OperationDashboardSummary = {
    pendingTodoCount: 8, processingTodoCount: 3, timeoutTodoCount: 2, highPriorityTodoCount: 3,
    pendingExceptionCount: 4, processingExceptionCount: 2, highPriorityExceptionCount: 2, closedExceptionCount: 5,
    urgentTodos: [
        { id: 1, todoNo: 'TODO20260708001', title: '土鸡蛋破损退款待审核', priority: 0, processRoleCode: 'AFTERSALE', status: 2, dueTime: '2026-07-08 18:00' },
        { id: 5, todoNo: 'TODO20260708005', title: '冷鲜猪肉 超期采购单审核', priority: 0, processRoleCode: 'PURCHASER', status: 0, dueTime: '2026-07-08 20:00' },
        { id: 2, todoNo: 'TODO20260708002', title: '幸福里自提点提现 ¥2,300', priority: 1, processRoleCode: 'FINANCE', status: 0, dueTime: '2026-07-09 12:00' },
        { id: 4, todoNo: 'TODO20260708004', title: '翠湖花园点 团长入驻申请', priority: 1, processRoleCode: 'CITY_OP', status: 0, dueTime: '2026-07-10 10:00' },
        { id: 3, todoNo: 'TODO20260708003', title: '本地番茄 上架审核', priority: 2, processRoleCode: 'CITY_OP', status: 1, dueTime: '2026-07-09 18:00' }
    ],
    warningExceptions: [
        { id: 1, exceptionNo: 'EX20260708001', title: '冷鲜猪肉库存告急，预计 2 天断货', priority: 0, sourceModule: '库存', status: 0 },
        { id: 2, exceptionNo: 'EX20260708002', title: '土鸡蛋批量破损，涉及 12 单', priority: 0, sourceModule: '履约', status: 1 }
    ]
};

export function getDashboardTrend() {
    // 恒为 mock，直至 mall-report 统计接口就绪
    return mockDelay(mockDashboardTrend);
}

export function getOperationDashboardSummary() {
    if (USE_MOCK) return mockDelay(mockDashboardSummary);
    return request<OperationDashboardSummary>('/operation/dashboard/summary');
}

export function pageOperationTodos(query: OperationTodoQuery) {
    if (USE_MOCK) {
        const list = mockDashboardSummary.urgentTodos.map((t) => ({
            ...t, todoType: 0, sourceBizType: '', sourceBizNo: '', createTime: t.dueTime
        })) as TodoDTO[];
        return mockDelay<PageResult<TodoDTO>>({ total: list.length, list });
    }
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<TodoDTO>>(`/operation/todos?${search.toString()}`);
}

export function pageOperationProducts(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<ProductDTO>>(`/product/products?${search.toString()}`);
}

export function pagePublishPeriods(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<PublishPeriodDTO>>(`/sale/periods?${search.toString()}`);
}

export function pageCategories(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<CategoryDTO[]>(`/product/categories?${search.toString()}`);
}

export function pageOperationOrders(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<OrderDTO>>(`/trade/orders?${search.toString()}`);
}

// 履约轨迹接口返回**裸数组**（非分页对象），按 orderId 聚合成时间线
export function listFulfillmentTracks(query: Record<string, string | number | undefined> = {}) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    const qs = search.toString();
    return request<FulfillmentTrackDTO[]>(`/trade/fulfillment-tracks${qs ? `?${qs}` : ''}`);
}

export function pageAfterSales(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<AfterSaleDTO>>(`/aftersale/after-sales?${search.toString()}`);
}

export function pageStockouts(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<StockoutDTO>>(`/trade/stockouts?${search.toString()}`);
}

export function pageOperationExceptions(query: Record<string, string | number | undefined>) {
    if (USE_MOCK) {
        const list = mockDashboardSummary.warningExceptions.map((e) => ({
            ...e, exceptionType: 1, ownerAccountId: 700007, createTime: '2026-07-08 09:00'
        })) as ExceptionRecordDTO[];
        return mockDelay<PageResult<ExceptionRecordDTO>>({ total: list.length, list });
    }
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<ExceptionRecordDTO>>(`/operation/exceptions?${search.toString()}`);
}

export function pageStations(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<StationDTO>>(`/station/base/stations?${search.toString()}`);
}

export function pageLeaders(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<LeaderDTO>>(`/station/base/leaders?${search.toString()}`);
}

export function pageStationLeaves(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<StationLeaveDTO>>(`/station/base/leaves?${search.toString()}`);
}

export function pageSupplierProfiles(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<SupplierProfileDTO>>(`/supplier/profiles?${search.toString()}`);
}

export function pagePurchases(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<PurchaseOrderDTO>>(`/supplier/purchases?${search.toString()}`);
}

export function pageSupplierDeliveries(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<DeliveryOrderDTO>>(`/supplier/deliveries?${search.toString()}`);
}

export function pageWithdraws(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<WithdrawApplyDTO>>(`/finance/withdraws?${search.toString()}`);
}

export function pageCommissions(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<CommissionDTO>>(`/finance/commissions?${search.toString()}`);
}

export function pageFinanceAccounts(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<FinanceAccountDTO>>(`/finance/accounts?${search.toString()}`);
}

export function pageFinanceFlows(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return request<PageResult<FinanceAccountFlowDTO>>(`/finance/accounts/flows?${search.toString()}`);
}
