import { request } from '@/utils/request';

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
    startTime?: string;
    endTime?: string;
    reason?: string;
    auditStatus: number;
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

export interface ReconciliationBatchDTO {
    id: number;
    reconcileNo: string;
    channelType: number;
    reconcileDate?: string;
    totalCount: number;
    successCount: number;
    diffCount: number;
    totalAmount: string | number;
    diffAmount: string | number;
    status: number;
    createTime?: string;
}

export interface SupplierSettlementDTO {
    id: number;
    settlementNo: string;
    supplierId: number;
    periodStartDate?: string;
    periodEndDate?: string;
    purchaseAmount: string | number;
    diffAmount: string | number;
    payableAmount: string | number;
    status: number;
    createTime?: string;
}

export interface SystemAccountDTO {
    id: number;
    accountNo: string;
    username: string;
    mobile?: string;
    accountType: number;
    loginPortalCode: string;
    subjectType?: number;
    subjectId?: number;
    status: number;
    lastLoginTime?: string;
    remark?: string;
}

export interface SystemRoleDTO {
    id: number;
    roleCode: string;
    roleName: string;
    portalCode: string;
    roleType: number;
    status: number;
    remark?: string;
}

export interface SystemMenuDTO {
    id: number;
    parentId?: number;
    portalCode: string;
    menuCode: string;
    menuName: string;
    routePath?: string;
    menuType: number;
    sortNo: number;
    visibleStatus: number;
    status: number;
}

export interface SystemDictItemDTO {
    id: number;
    dictCode: string;
    itemCode: string;
    itemName: string;
    itemValue: number;
    sortNo: number;
    status: number;
}

export interface DriverSignRecordDTO {
    id: number;
    signNo: string;
    deliveryId: number;
    stationId: number;
    driverAccountId: number;
    signType: number;
    longitude?: string | number;
    latitude?: string | number;
    remark?: string;
    createTime?: string;
}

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

interface DashboardSnapshotDTO {
    statDate: string;
    metricJson: string;
}

function parseMetric(json: string) {
    try { return JSON.parse(json || '{}') as Record<string, number>; } catch { return {}; }
}

export async function getDashboardTrend(): Promise<DashboardTrend> {
    const result = await request<PageResult<DashboardSnapshotDTO>>('/report/dashboard/trends?pageNum=1&pageSize=200&reportType=1&status=1');
    const list = [...result.list].reverse();
    const metrics = list.map((item) => parseMetric(item.metricJson));
    const latest = metrics[metrics.length - 1] || {};
    return {
        gmvToday: latest.pay_amount == null ? '-' : `¥${latest.pay_amount}`,
        gmvDelta: '-',
        ordersToday: latest.order_count == null ? '-' : String(latest.order_count),
        ordersDelta: '-',
        refundRate: latest.refund_rate == null ? '-' : `${latest.refund_rate}%`,
        refundDelta: '-',
        days: list.map((item) => item.statDate),
        gmv: metrics.map((item) => Number(item.pay_amount || 0)),
        orders: metrics.map((item) => Number(item.order_count || 0))
    };
}

export function getOperationDashboardSummary() {
    return request<OperationDashboardSummary>('/operation/dashboard/summary');
}

export function pageOperationTodos(query: OperationTodoQuery) {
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

export function approveAfterSale(id: number) {
    return request<AfterSaleDTO>(`/aftersale/after-sales/${id}/audit`, { method: 'POST' });
}

export function rejectAfterSale(id: number) {
    return request<AfterSaleDTO>(`/aftersale/after-sales/${id}/audit`, { method: 'PATCH' });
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
    return request<PageResult<StationLeaveDTO>>(`/station/management/leaves?${search.toString()}`);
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

export interface FinanceCapabilitiesDTO {
    payoutEnabled: boolean;
}

export function getFinanceCapabilities() {
    return request<FinanceCapabilitiesDTO>('/finance/capabilities');
}

export function auditWithdraw(id: number, approved: boolean, remark?: string) {
    return request<WithdrawApplyDTO>(`/finance/withdraws/${id}/audit`, {
        method: 'POST',
        body: JSON.stringify({ approved, remark })
    });
}

export function executeWithdraw(id: number, success: boolean, channelPayNo?: string, failReason?: string) {
    return request<WithdrawApplyDTO>(`/finance/withdraws/${id}/pay`, {
        method: 'POST',
        body: JSON.stringify({ success, channelPayNo, failReason })
    });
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

function buildSearch(query: Record<string, string | number | undefined>) {
    const search = new URLSearchParams();
    Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
            search.set(key, String(value));
        }
    });
    return search.toString();
}

export function pageReconciliations(query: Record<string, string | number | undefined>) {
    return request<PageResult<ReconciliationBatchDTO>>(`/finance/settlements/reconciliations?${buildSearch(query)}`);
}

export function pageSupplierSettlements(query: Record<string, string | number | undefined>) {
    return request<PageResult<SupplierSettlementDTO>>(`/finance/settlements/supplier?${buildSearch(query)}`);
}

export function pageSystemAccounts(query: Record<string, string | number | undefined>) {
    return request<PageResult<SystemAccountDTO>>(`/system/accounts?${buildSearch(query)}`);
}

export function pageSystemRoles(query: Record<string, string | number | undefined>) {
    return request<PageResult<SystemRoleDTO>>(`/system/roles?${buildSearch(query)}`);
}

export function listSystemMenus(query: Record<string, string | number | undefined> = {}) {
    const qs = buildSearch(query);
    return request<SystemMenuDTO[]>(`/system/menus${qs ? `?${qs}` : ''}`);
}

export function listSystemDictItems(query: Record<string, string | number | undefined> = {}) {
    const qs = buildSearch(query);
    return request<SystemDictItemDTO[]>(`/system/dicts/items${qs ? `?${qs}` : ''}`);
}

export function pageDriverSignRecords(query: Record<string, string | number | undefined>) {
    return request<PageResult<DriverSignRecordDTO>>(`/wms/outbound/driver-sign-records?${buildSearch(query)}`);
}

export function pageStationLeaders(query: Record<string, string | number | undefined>) {
    return request<PageResult<{ id: number; stationId: number; leaderId: number; primaryFlag: number; status: number }>>(
        `/station/base/station-leaders?${buildSearch(query)}`
    );
}
