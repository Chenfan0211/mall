import { request, type WarehouseRequestOptions } from '@/utils/request';

export interface PageResult<T> {
    total: number;
    list: T[];
}

export interface WmsBusinessSnapshotDTO {
    productName?: string;
    skuNo?: string;
    skuName?: string;
    specText?: string;
    unitName?: string;
    barcode?: string;
    imageUrl?: string;
    supplierName?: string;
    stationName?: string;
    stationAddress?: string;
    stationContactName?: string;
    stationContactMobile?: string;
    accountName?: string;
    locationName?: string;
}

export interface InboundOrderDTO {
    id: number;
    inboundNo: string;
    sourceType?: number;
    sourceNo?: string;
    purchaseId?: number;
    deliveryId?: number;
    supplierId: number;
    warehouseId: number;
    status: number;
    receiveAccountId?: number;
    receiveTime?: string;
    createTime?: string;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface InboundItemDTO {
    id: number;
    inboundId: number;
    skuId: number;
    supplierId: number;
    expectedQty: number;
    receivedQty: number;
    rejectedQty: number;
    damagedQty: number;
    batchNo?: string;
    productionDate?: string;
    shelfLifeDays?: number;
    diffReason?: string;
    createTime?: string;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface InventoryDTO {
    id: number;
    warehouseId: number;
    zoneId: number;
    locationId: number;
    skuId: number;
    supplierId: number;
    batchNo: string;
    inStockQty: number;
    lockedQty: number;
    availableQty: number;
    frozenQty: number;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface PutawayTaskDTO {
    id: number;
    putawayNo: string;
    inboundId: number;
    skuId: number;
    warehouseId: number;
    putawayQty: number;
    actualQty?: number;
    status: number;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface PickTaskDTO {
    id: number;
    pickNo: string;
    warehouseId: number;
    lineId: number;
    requiredQty?: number;
    actualQty?: number;
    shortageQty?: number;
    status: number;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface DeliveryOrderDTO {
    id: number;
    deliveryNo: string;
    warehouseId: number;
    lineId: number;
    driverAccountId?: number;
    deliveryDate?: string;
    status: number;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface LoadingItemDTO {
    id: number;
    loadingId: number;
    stationId: number;
    skuId: number;
    requiredQty: number;
    actualQty: number;
    outboundQty: number;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface DeliveryStationDTO {
    id: number;
    deliveryId: number;
    stationId: number;
    deliverySort: number;
    status: number;
    arriveTime?: string;
    completeTime?: string;
    remark?: string;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface ReturnHandoverDTO {
    id: number;
    returnNo: string;
    deliveryId: number;
    stationId: number;
    skuId: number;
    returnQty: number;
    reasonType: number;
    status: number;
    remark?: string;
    createTime?: string;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface WmsTaskItemDTO {
    id: number;
    skuId: number;
    stationId?: number;
    plannedQty: number;
    actualQty: number;
    shortageQty: number;
    batchNo?: string;
    snapshot?: WmsBusinessSnapshotDTO;
}

export interface WmsTaskDetailDTO {
    taskType: string;
    taskId: number;
    bizNo: string;
    sourceNo?: string;
    warehouseName?: string;
    lineName?: string;
    driverName?: string;
    status: number;
    plannedQty: number;
    actualQty: number;
    shortageQty?: number;
    createTime?: string;
    completeTime?: string;
    items: WmsTaskItemDTO[];
}

export interface WmsDeliveryRouteDTO {
    deliveryId: number;
    deliveryNo: string;
    status: number;
    deliveryDate?: string;
    warehouseName?: string;
    lineName?: string;
    driverName?: string;
    driverMobile?: string;
    vehicleNo?: string;
    cargoCount: number;
    stations: DeliveryStationDTO[];
    items: WmsTaskItemDTO[];
}

export interface WmsWorkbenchDTO {
    pendingInbound: number;
    pendingPutaway: number;
    pendingPick: number;
    pendingLoading: number;
    pendingReturn: number;
    frozenInventory: number;
    completedToday: number;
    todos: Array<{ taskType: string; taskId: number; bizNo: string; status: number; title: string; createTime?: string }>;
    outboundTrend: Array<{ date: string; orderCount: number; outboundQty: number }>;
}

export interface WmsCommandPayload {
    accountId: number;
    idempotentKey: string;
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

export function pageInboundOrders(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<InboundOrderDTO>>(`/wms/inbound/orders?${buildSearch(query)}`, options);
}

export function pageInboundItems(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<InboundItemDTO>>(`/wms/inbound/items?${buildSearch(query)}`, options);
}

export function pagePutawayTasks(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<PutawayTaskDTO>>(`/wms/inbound/putaway-tasks?${buildSearch(query)}`, options);
}

export function pageInventories(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<InventoryDTO>>(`/wms/inventory/stocks?${buildSearch(query)}`, options);
}

export function pagePickTasks(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<PickTaskDTO>>(`/wms/outbound/picks?${buildSearch(query)}`, options);
}

export function pageDeliveryOrders(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<DeliveryOrderDTO>>(`/wms/outbound/deliveries?${buildSearch(query)}`, options);
}

export function pageLoadingItems(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<LoadingItemDTO>>(`/wms/outbound/loading-items?${buildSearch(query)}`, options);
}

export function pageDeliveryStations(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<DeliveryStationDTO>>(`/wms/outbound/delivery-stations?${buildSearch(query)}`, options);
}

export function pageReturnHandovers(query: Record<string, string | number | undefined>, options: WarehouseRequestOptions = {}) {
    return request<PageResult<ReturnHandoverDTO>>(`/wms/outbound/returns?${buildSearch(query)}`, options);
}

export function getWmsWorkbench(warehouseId?: number, options: WarehouseRequestOptions = {}) {
    return request<WmsWorkbenchDTO>(`/wms/read-model/workbench?${buildSearch({ warehouseId })}`, options);
}

export function getWmsTaskDetail(taskType: string, taskId: number, options: WarehouseRequestOptions = {}) {
    return request<WmsTaskDetailDTO>(`/wms/read-model/tasks/${taskType}/${taskId}`, options);
}

export function getWmsDeliveryRoute(deliveryId: number, options: WarehouseRequestOptions = {}) {
    return request<WmsDeliveryRouteDTO>(`/wms/read-model/delivery-routes/${deliveryId}`, options);
}

export interface WmsCommandPayload {
    accountId: number;
    idempotentKey: string;
}

export function startDelivery(deliveryId: number, payload: WmsCommandPayload, options: WarehouseRequestOptions = {}) {
    return request<DeliveryOrderDTO>(`/wms/outbound/deliveries/${deliveryId}/start`, {
        ...options,
        method: 'POST',
        data: payload
    });
}

export function arriveStation(stationId: number, payload: WmsCommandPayload, options: WarehouseRequestOptions = {}) {
    return request<DeliveryStationDTO>(`/wms/outbound/delivery-stations/${stationId}/arrive`, {
        ...options,
        method: 'POST',
        data: payload
    });
}
