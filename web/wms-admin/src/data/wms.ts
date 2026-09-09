import { reactive, ref } from 'vue';
import {
    getWmsWorkbench, pageDeliveryOrders, pageDeliveryStations, pageDrivers, pageInboundItems,
    pageInboundOrders, pageInventories, pageInventoryLogs,
    pageLines, pageLoadingOrders, pageOperationLogs, pageOutboundOrders, pagePickTasks,
    pagePutawayTasks, pageReturnHandovers, pageWarehouses, pageWaveBatches, pageZones,
    pageLocations, pageSupplierDeliveries, pageSupplierPurchaseItems, pageSupplierPurchases,
    pageSuppliers, type PageResult
} from '@/api/wms';
import { STATUS_CODES, statusLabel } from '@/generated/status-contracts';

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
export interface StatusMeta { text: string; type: TagType }
type MissingNumber = number | string;

export interface KpiItem { label: string; value: string; delta: string; up: boolean; icon: string; tone: TagType }
export interface TodoItem { title: string; desc: string; level: TagType; time: string }
export interface PurchaseArrival { poNo: string; supplier: string; skuName: string; planQty: MissingNumber; unit: string; planArrive: string; warehouse: string; status: string }
export interface InboundRow { inboundNo: string; sourceNo: string; supplier: string; skuName: string; planQty: MissingNumber; receiveQty: MissingNumber; warehouse: string; receiveTime: string; status: string }
export interface PutawayRow { putawayNo: string; inboundNo: string; skuName: string; qty: number; fromZone: string; targetZone: string; targetLocation: string; status: string }
export interface InventoryRow { skuName: string; batchNo: string; zone: string; location: string; inStock: number; locked: number; available: number; frozen: number }
export interface StockFlowRow { logNo: string; time: string; skuName: string; changeType: string; before: number; change: number; after: number; bizNo: string; operator: string }
export interface OutboundRow { id: number; outboundNo: string; loadingNo: string; line: string; outboundQty: number; outboundTime: string; operator: string; status: string }
export interface OutboundItem { skuName: string; qty: number; batchNo: string }
export interface PickRow { id: number; pickNo: string; waveNo: string; line: string; picker: string; requiredQty: MissingNumber; actualQty: MissingNumber; shortageQty: MissingNumber; status: string }
export interface LoadingRow { id: number; loadingNo: string; waveNo: string; line: string; driver: string; requiredQty: MissingNumber; actualQty: MissingNumber; loadTime: string; status: string }
export interface DeliveryRow { deliveryNo: string; line: string; driver: string; deliveryDate: string; stationCount: MissingNumber; signedCount: MissingNumber; status: string }
export interface ReturnRow { returnNo: string; deliveryNo: string; station: string; skuName: string; returnQty: MissingNumber; reason: string; driver: string; status: string }
export interface WarehouseRow { code: string; name: string; city: string; type: string; manager: string; status: string }
export interface ZoneRow { code: string; name: string; type: string; status: string }
export interface LineRow { code: string; name: string; driver: string; status: string }
export interface DriverRow { driverNo: string; name: string; mobile: string; vehicleNo: string; status: string }
export interface WmsLogRow { time: string; operator: string; role: string; module: string; action: string; bizNo: string; result: string }

export const supervisorKpis = reactive<KpiItem[]>([]);
export const supervisorTodos = reactive<TodoItem[]>([]);
export const outboundTrend = reactive({ days: [] as string[], onTime: [] as number[], volume: [] as number[] });
export const purchaseArrivals = reactive<PurchaseArrival[]>([]);
export const inboundRows = reactive<InboundRow[]>([]);
export const putawayRows = reactive<PutawayRow[]>([]);
export const inventoryRows = reactive<InventoryRow[]>([]);
export const stockFlowRows = reactive<StockFlowRow[]>([]);
export const outboundRows = reactive<OutboundRow[]>([]);
export const outboundItems = reactive<Record<string, OutboundItem[]>>({});
export const pickRows = reactive<PickRow[]>([]);
export const loadingRows = reactive<LoadingRow[]>([]);
export const deliveryRows = reactive<DeliveryRow[]>([]);
export const returnRows = reactive<ReturnRow[]>([]);
export const warehouses = reactive<WarehouseRow[]>([]);
export const zones = reactive<ZoneRow[]>([]);
export const lines = reactive<LineRow[]>([]);
export const drivers = reactive<DriverRow[]>([]);
export const wmsLogs = reactive<WmsLogRow[]>([]);
export const zoneOptions = reactive<string[]>([]);
export const locationOptions = reactive<Record<string, string[]>>({});
export const wmsDataLoading = ref(false);
export const wmsDataError = ref('');

const purchaseStatus = STATUS_CODES.PURCHASE_ORDER;
const inboundStatus = STATUS_CODES.WMS_INBOUND_ORDER;
const pickStatus = STATUS_CODES.WMS_PICK_TASK;
const loadingStatus = STATUS_CODES.WMS_LOADING_ORDER;
const outboundStatus = STATUS_CODES.WMS_OUTBOUND_ORDER;
const deliveryStatus = STATUS_CODES.WMS_DELIVERY_ORDER;

export const purchaseStatusMap: Record<string, StatusMeta> = {
    wait_confirm: { text: statusLabel('PURCHASE_ORDER', purchaseStatus.WAIT_CONFIRM), type: 'warn' },
    confirmed: { text: statusLabel('PURCHASE_ORDER', purchaseStatus.CONFIRMED), type: 'pri' },
    wait_delivery: { text: statusLabel('PURCHASE_ORDER', purchaseStatus.WAIT_DELIVERY), type: 'warn' },
    delivering: { text: statusLabel('PURCHASE_ORDER', purchaseStatus.DELIVERING), type: 'pri' },
    received: { text: statusLabel('PURCHASE_ORDER', purchaseStatus.RECEIVED), type: 'ok' }
};
export const inboundStatusMap: Record<string, StatusMeta> = {
    wait_arrival: { text: statusLabel('WMS_INBOUND_ORDER', inboundStatus.WAIT_ARRIVAL), type: 'warn' },
    wait_receive: { text: statusLabel('WMS_INBOUND_ORDER', inboundStatus.WAIT_RECEIVE), type: 'warn' },
    receiving: { text: statusLabel('WMS_INBOUND_ORDER', inboundStatus.RECEIVING), type: 'pri' },
    wait_putaway: { text: statusLabel('WMS_INBOUND_ORDER', inboundStatus.WAIT_PUTAWAY), type: 'pri' },
    putawaying: { text: statusLabel('WMS_INBOUND_ORDER', inboundStatus.PUTAWAYING), type: 'pri' },
    on_shelf: { text: statusLabel('WMS_INBOUND_ORDER', inboundStatus.ON_SHELF), type: 'ok' }
};
export const putawayStatusMap: Record<string, StatusMeta> = { wait: { text: '待上架', type: 'warn' }, wait_bind: { text: '待分配库位', type: 'pri' }, doing: { text: '上架中', type: 'pri' }, done: { text: '已上架', type: 'ok' } };
export const outboundStatusMap: Record<string, StatusMeta> = {
    wait: { text: statusLabel('WMS_OUTBOUND_ORDER', outboundStatus.WAIT_OUTBOUND), type: 'warn' },
    done: { text: statusLabel('WMS_OUTBOUND_ORDER', outboundStatus.OUTBOUNDED), type: 'ok' },
    cancelled: { text: statusLabel('WMS_OUTBOUND_ORDER', outboundStatus.CANCELLED), type: 'danger' }
};
export const pickStatusMap: Record<string, StatusMeta> = {
    wait: { text: statusLabel('WMS_PICK_TASK', pickStatus.WAIT_PICK), type: 'warn' },
    picking: { text: statusLabel('WMS_PICK_TASK', pickStatus.PICKING), type: 'pri' },
    done: { text: statusLabel('WMS_PICK_TASK', pickStatus.PICKED), type: 'ok' },
    shortage: { text: statusLabel('WMS_PICK_TASK', pickStatus.DIFFERENCE), type: 'danger' }
};
export const loadingStatusMap: Record<string, StatusMeta> = {
    wait_load: { text: statusLabel('WMS_LOADING_ORDER', loadingStatus.WAIT_LOAD), type: 'warn' },
    loaded: { text: statusLabel('WMS_LOADING_ORDER', loadingStatus.LOADED_WAIT_OUTBOUND), type: 'pri' },
    outbound: { text: statusLabel('WMS_LOADING_ORDER', loadingStatus.OUTBOUNDED), type: 'ok' }
};
export const deliveryStatusMap: Record<string, StatusMeta> = {
    wait: { text: statusLabel('WMS_DELIVERY_ORDER', deliveryStatus.WAIT_DELIVERY), type: 'warn' },
    delivering: { text: statusLabel('WMS_DELIVERY_ORDER', deliveryStatus.DELIVERING), type: 'pri' },
    done: { text: statusLabel('WMS_DELIVERY_ORDER', deliveryStatus.COMPLETED), type: 'ok' },
    exception: { text: statusLabel('WMS_DELIVERY_ORDER', deliveryStatus.EXCEPTION), type: 'danger' }
};
export const returnStatusMap: Record<string, StatusMeta> = { wait_confirm: { text: '待主管确认', type: 'warn' }, confirmed: { text: '已确认回仓', type: 'ok' }, closed: { text: '已关闭', type: 'danger' } };
export const logResultMap: Record<string, StatusMeta> = { success: { text: '成功', type: 'ok' }, fail: { text: '失败', type: 'danger' } };

const EMPTY = '暂无';
const fmt = (value?: string) => value ? value.replace('T', ' ').slice(0, 16) : EMPTY;
const text = (value?: string | number | null) => value === undefined || value === null || value === '' ? EMPTY : String(value);
const enabled = (value: number) => value === 1 ? '启用' : '停用';
const statusBy = (value: number, states: Readonly<Record<number, string>>) => states[value] || String(value);
const PAGE_SIZE = 200;
const list = <T>(result: PromiseSettledResult<PageResult<T>>) => {
    if (result.status === 'rejected') throw result.reason;
    return result.value.list;
};
const groupBy = <T>(rows: T[], keyOf: (row: T) => number) => rows.reduce((groups, row) => {
    const key = keyOf(row);
    groups.set(key, [...(groups.get(key) || []), row]);
    return groups;
}, new Map<number, T[]>());

async function load() {
    const base = await Promise.allSettled([
        pageWarehouses({ pageNum: 1, pageSize: PAGE_SIZE }), pageZones({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageLocations({ pageNum: 1, pageSize: PAGE_SIZE }), pageLines({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageDrivers({ pageNum: 1, pageSize: PAGE_SIZE }), pageSuppliers({ pageNum: 1, pageSize: PAGE_SIZE })
    ]);
    const warehouseList = list(base[0]); const zoneList = list(base[1]); const locationList = list(base[2]); const lineList = list(base[3]); const driverList = list(base[4]); const supplierList = list(base[5]);
    const warehouseNames = Object.fromEntries(warehouseList.map((x) => [x.id, x.warehouseName]));
    const zoneNames = Object.fromEntries(zoneList.map((x) => [x.id, x.zoneName]));
    const locationNames = Object.fromEntries(locationList.map((x) => [x.id, x.locationName]));
    const lineNames = Object.fromEntries(lineList.map((x) => [x.id, x.lineName]));
    const driverNames = Object.fromEntries(driverList.map((x) => [x.accountId, x.driverName]));
    const supplierNames = Object.fromEntries(supplierList.map((x) => [x.id, x.supplierName]));
    warehouses.splice(0, warehouses.length, ...warehouseList.map((x) => ({ code: x.warehouseCode, name: x.warehouseName, city: text(x.cityId), type: text(x.warehouseType), manager: text(x.snapshot?.accountName), status: enabled(x.status) })));
    zones.splice(0, zones.length, ...zoneList.map((x) => ({ code: x.zoneCode, name: x.zoneName, type: String(x.zoneType), status: enabled(x.status) })));
    lines.splice(0, lines.length, ...lineList.map((x) => ({ code: x.lineCode, name: x.lineName, driver: text(driverNames[x.defaultDriverAccountId]), status: enabled(x.status) })));
    drivers.splice(0, drivers.length, ...driverList.map((x) => ({ driverNo: x.driverNo, name: x.driverName, mobile: text(x.driverMobile), vehicleNo: text(x.vehicleNo), status: enabled(x.status) })));
    zoneOptions.splice(0, zoneOptions.length, ...zoneList.map((x) => x.zoneName));
    locationList.forEach((x) => { const zone = zoneNames[x.zoneId] || EMPTY; (locationOptions[zone] ||= []).push(x.locationName); });

    const workbench = await getWmsWorkbench();

    const data = await Promise.allSettled([
        pageInboundOrders({ pageNum: 1, pageSize: PAGE_SIZE }), pagePutawayTasks({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageInventories({ pageNum: 1, pageSize: PAGE_SIZE }), pageInventoryLogs({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageWaveBatches({ pageNum: 1, pageSize: PAGE_SIZE }), pagePickTasks({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageLoadingOrders({ pageNum: 1, pageSize: PAGE_SIZE }), pageOutboundOrders({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageDeliveryOrders({ pageNum: 1, pageSize: PAGE_SIZE }), pageReturnHandovers({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageOperationLogs({ pageNum: 1, pageSize: PAGE_SIZE }), pageInboundItems({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageDeliveryStations({ pageNum: 1, pageSize: PAGE_SIZE }), pageSupplierPurchases({ pageNum: 1, pageSize: PAGE_SIZE }),
        pageSupplierPurchaseItems({ pageNum: 1, pageSize: PAGE_SIZE }), pageSupplierDeliveries({ pageNum: 1, pageSize: PAGE_SIZE })
    ]);
    const inbounds = list(data[0]); const putaways = list(data[1]); const inventories = list(data[2]); const logs = list(data[3]);
    const waves = list(data[4]); const picks = list(data[5]); const loading = list(data[6]); const outbounds = list(data[7]);
    const deliveries = list(data[8]); const returns = list(data[9]); const operations = list(data[10]);
    const inboundItemsList = list(data[11]); const deliveryStations = list(data[12]);
    const purchases = list(data[13]); const purchaseItems = list(data[14]); const supplierDeliveries = list(data[15]);
    const inboundNos = Object.fromEntries(inbounds.map((x) => [x.id, x.inboundNo]));
    const waveNos = Object.fromEntries(waves.map((x) => [x.id, x.waveNo]));
    const loadingNos = Object.fromEntries(loading.map((x) => [x.id, x.loadingNo]));
    const deliveryNos = Object.fromEntries(deliveries.map((x) => [x.id, x.deliveryNo]));
    const inboundItemsByOrder = groupBy(inboundItemsList, (item) => item.inboundId);
    const skuNames = Object.fromEntries(inboundItemsList.map((item) => [item.skuId, item.snapshot?.skuName || item.snapshot?.productName]));
    const purchaseItemsByOrder = groupBy(purchaseItems, (item) => item.purchaseId);
    const deliveryByPurchase = Object.fromEntries(supplierDeliveries.map((item) => [item.purchaseId, item]));
    const stationsByDelivery = groupBy(deliveryStations, (item) => item.deliveryId);
    purchaseArrivals.splice(0, purchaseArrivals.length, ...purchases.map((purchase) => {
        const items = purchaseItemsByOrder.get(purchase.id) || [];
        const delivery = deliveryByPurchase[purchase.id];
        return { poNo: purchase.purchaseNo, supplier: text(supplierNames[purchase.supplierId]), skuName: items.length ? text(skuNames[items[0].skuId] || `SKU ${items[0].skuId}`) : EMPTY, planQty: items.reduce((sum, item) => sum + Number(item.purchaseQty || 0), 0), unit: '件', planArrive: fmt(delivery?.expectedArrivalTime || purchase.expectedArrivalTime), warehouse: text(warehouseNames[purchase.warehouseId]), status: statusBy(purchase.purchaseStatus, {
            [purchaseStatus.WAIT_CONFIRM]: 'wait_confirm', [purchaseStatus.CONFIRMED]: 'confirmed',
            [purchaseStatus.WAIT_DELIVERY]: 'wait_delivery', [purchaseStatus.DELIVERING]: 'delivering',
            [purchaseStatus.RECEIVED]: 'received'
        }) };
    }));
    inboundRows.splice(0, inboundRows.length, ...inbounds.map((x) => { const items = inboundItemsByOrder.get(x.id) || []; return { inboundNo: x.inboundNo, sourceNo: text(x.sourceNo), supplier: text(x.snapshot?.supplierName || supplierNames[x.supplierId]), skuName: items.length ? text(items[0].snapshot?.skuName || items[0].snapshot?.productName) : EMPTY, planQty: items.reduce((sum, item) => sum + Number(item.expectedQty || 0), 0), receiveQty: items.reduce((sum, item) => sum + Number(item.receivedQty || 0), 0), warehouse: text(warehouseNames[x.warehouseId]), receiveTime: fmt(x.receiveTime), status: statusBy(x.status, {
        [inboundStatus.WAIT_ARRIVAL]: 'wait_arrival', [inboundStatus.WAIT_RECEIVE]: 'wait_receive',
        [inboundStatus.RECEIVING]: 'receiving', [inboundStatus.WAIT_PUTAWAY]: 'wait_putaway',
        [inboundStatus.PUTAWAYING]: 'putawaying', [inboundStatus.ON_SHELF]: 'on_shelf'
    }) }; }));
    putawayRows.splice(0, putawayRows.length, ...putaways.map((x) => ({ putawayNo: x.putawayNo, inboundNo: text(inboundNos[x.inboundId]), skuName: text(x.snapshot?.skuName || x.snapshot?.productName), qty: x.actualQty ?? x.putawayQty, fromZone: text(x.fromZoneId ? zoneNames[x.fromZoneId] : null), targetZone: text(x.targetZoneId ? zoneNames[x.targetZoneId] : null), targetLocation: text(x.snapshot?.locationName || (x.targetLocationId ? locationNames[x.targetLocationId] : null)), status: statusBy(x.status, { 10: 'wait', 20: 'wait_bind', 30: 'doing', 40: 'done' }) })));
    inventoryRows.splice(0, inventoryRows.length, ...inventories.map((x) => ({ skuName: text(x.snapshot?.skuName || x.snapshot?.productName), batchNo: text(x.batchNo), zone: text(zoneNames[x.zoneId]), location: text(x.snapshot?.locationName || locationNames[x.locationId]), inStock: x.inStockQty, locked: x.lockedQty, available: x.availableQty, frozen: x.frozenQty })));
    stockFlowRows.splice(0, stockFlowRows.length, ...logs.map((x) => ({ logNo: x.logNo, time: fmt(x.createTime), skuName: text(x.snapshot?.skuName || x.snapshot?.productName), changeType: String(x.changeType), before: x.beforeQty, change: x.changeQty, after: x.afterQty, bizNo: text(x.bizNo), operator: text(x.snapshot?.accountName) })));
    pickRows.splice(0, pickRows.length, ...picks.map((x) => ({ id: x.id, pickNo: x.pickNo, waveNo: text(x.waveId ? waveNos[x.waveId] : null), line: text(lineNames[x.lineId]), picker: text(x.snapshot?.accountName), requiredQty: x.requiredQty ?? 0, actualQty: x.actualQty ?? 0, shortageQty: x.shortageQty ?? 0, status: statusBy(x.status, {
        [pickStatus.WAIT_PICK]: 'wait', [pickStatus.PICKING]: 'picking',
        [pickStatus.PICKED]: 'done', [pickStatus.DIFFERENCE]: 'shortage'
    }) })));
    loadingRows.splice(0, loadingRows.length, ...loading.map((x) => ({ id: x.id, loadingNo: x.loadingNo, waveNo: text(x.waveId ? waveNos[x.waveId] : null), line: text(lineNames[x.lineId]), driver: text(x.snapshot?.accountName || (x.driverAccountId ? driverNames[x.driverAccountId] : null)), requiredQty: x.requiredQty ?? 0, actualQty: x.actualQty ?? 0, loadTime: fmt(x.loadTime), status: statusBy(x.status, {
        [loadingStatus.WAIT_LOAD]: 'wait_load', [loadingStatus.LOADED_WAIT_OUTBOUND]: 'loaded',
        [loadingStatus.OUTBOUNDED]: 'outbound'
    }) })));
    outboundRows.splice(0, outboundRows.length, ...outbounds.map((x) => ({ id: x.id, outboundNo: x.outboundNo, loadingNo: text(x.loadingId ? loadingNos[x.loadingId] : null), line: text(lineNames[x.lineId]), outboundQty: x.outboundQty, outboundTime: fmt(x.outboundTime), operator: text(x.snapshot?.accountName), status: statusBy(x.status, {
        [outboundStatus.WAIT_OUTBOUND]: 'wait', [outboundStatus.OUTBOUNDED]: 'done',
        [outboundStatus.CANCELLED]: 'cancelled'
    }) })));
    deliveryRows.splice(0, deliveryRows.length, ...deliveries.map((x) => { const stations = stationsByDelivery.get(x.id) || []; return { deliveryNo: x.deliveryNo, line: text(lineNames[x.lineId]), driver: text(x.snapshot?.accountName || (x.driverAccountId ? driverNames[x.driverAccountId] : null)), deliveryDate: text(x.deliveryDate), stationCount: stations.length, signedCount: stations.filter((station) => Number(station.status) >= STATUS_CODES.WMS_DELIVERY_STATION.COMPLETED).length, status: statusBy(x.status, {
        [deliveryStatus.WAIT_DELIVERY]: 'wait', [deliveryStatus.DELIVERING]: 'delivering',
        [deliveryStatus.COMPLETED]: 'done', [deliveryStatus.EXCEPTION]: 'exception'
    }) }; }));
    returnRows.splice(0, returnRows.length, ...returns.map((x) => ({ returnNo: x.returnNo, deliveryNo: text(x.deliveryId ? deliveryNos[x.deliveryId] : null), station: text(x.snapshot?.stationName), skuName: text(x.snapshot?.skuName || x.snapshot?.productName), returnQty: x.returnQty ?? 0, reason: text(x.remark || (x.reasonType != null ? String(x.reasonType) : null)), driver: text(x.snapshot?.accountName || (x.driverAccountId ? driverNames[x.driverAccountId] : null)), status: statusBy(x.status, { 10: 'wait_confirm', 20: 'confirmed', 30: 'closed' }) })));
    wmsLogs.splice(0, wmsLogs.length, ...operations.map((x) => ({ time: fmt(x.createTime), operator: text(x.snapshot?.accountName), role: text(x.roleCode), module: text(x.moduleCode), action: text(x.actionCode), bizNo: text(x.bizNo), result: x.resultStatus === 1 ? 'success' : 'fail' })));
    supervisorKpis.splice(0, supervisorKpis.length,
        { label: '待收货', value: String(workbench.pendingInbound), delta: EMPTY, up: false, icon: 'PackageCheck', tone: 'pri' },
        { label: '上架任务', value: String(workbench.pendingPutaway), delta: EMPTY, up: false, icon: 'ArrowUpToLine', tone: 'warn' },
        { label: '拣货任务', value: String(workbench.pendingPick), delta: EMPTY, up: false, icon: 'ListChecks', tone: 'ok' },
        { label: '缺货数量', value: String(picks.reduce((sum, x) => sum + (x.shortageQty || 0), 0)), delta: EMPTY, up: false, icon: 'TriangleAlert', tone: 'danger' }
    );
    supervisorTodos.splice(0, supervisorTodos.length, ...workbench.todos.map((x) => ({ title: x.title, desc: `${x.taskType} ${x.bizNo}`, level: 'pri' as const, time: fmt(x.createTime) })));
    outboundTrend.days.splice(0, outboundTrend.days.length, ...workbench.outboundTrend.map((x) => x.date));
    outboundTrend.onTime.splice(0, outboundTrend.onTime.length, ...workbench.outboundTrend.map((x) => x.orderCount));
    outboundTrend.volume.splice(0, outboundTrend.volume.length, ...workbench.outboundTrend.map((x) => x.outboundQty));
}

export async function loadWmsData() {
    wmsDataLoading.value = true;
    wmsDataError.value = '';
    try {
        await load();
    } catch (error) {
        wmsDataError.value = error instanceof Error ? error.message : '仓储数据加载失败';
        throw error;
    } finally {
        wmsDataLoading.value = false;
    }
}
