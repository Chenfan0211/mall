import {
    getWmsDeliveryRoute,
    getWmsTaskDetail,
    getWmsWorkbench,
    pageDeliveryOrders,
    pageInboundItems,
    pageInboundOrders,
    pageInventories,
    pagePickTasks,
    pagePutawayTasks,
    pageReturnHandovers,
    type DeliveryOrderDTO,
    type InboundItemDTO,
    type InboundOrderDTO,
    type InventoryDTO,
    type PageResult,
    type PickTaskDTO,
    type PutawayTaskDTO,
    type ReturnHandoverDTO,
    type WmsDeliveryRouteDTO,
    type WmsTaskDetailDTO
} from '@/api/wms';
import { getToken, setToken } from '@/utils/request';
import { STATUS_CODES } from '@/generated/status-contracts';

const EMPTY = '暂无';

export type WarehouseRole = 'receiver' | 'buyer' | 'picker' | 'recheck' | 'driver' | 'manager';
export type LegacyWarehouseRole = WarehouseRole | 'loader' | 'supervisor';
export type StatusTone = 'green' | 'blue' | 'amber' | 'red' | 'gray';
export type DashboardSource = 'api';

export type TaskStatus =
    | '待处理'
    | '待接单'
    | '待收货'
    | '收货中'
    | '待确认收货'
    | '已收货'
    | '质检异常'
    | '草稿'
    | '待采购审核'
    | '待送货'
    | '已到仓'
    | '待采购确认'
    | '入库异常'
    | '待拣货'
    | '拣货中'
    | '待记录履约缺货'
    | '已拣货'
    | '待装车'
    | '已装车待出库'
    | '已出库'
    | '待发车'
    | '配送中'
    | '待回仓'
    | '已完成'
    | '已上架'
    | '提交结果待确认'
    | '已关闭';

export interface WarehouseKpi {
    label: string;
    value: string | number;
    target: 'tasks' | 'inventory' | 'profile' | 'manager';
}

export interface WarehouseQuickAction {
    label: string;
    desc: string;
    target: WarehouseActionTarget;
}

export type WarehouseActionTarget =
    | 'tasks'
    | 'inventory'
    | 'receiveArea'
    | 'receiveScan'
    | 'receiveQuality'
    | 'purchaseCreate'
    | 'purchaseReceipt'
    | 'pickWork'
    | 'pickShortage'
    | 'recheckWork'
    | 'loadingReceipt'
    | 'driverDelivery'
    | 'driverReturns'
    | 'driverHandover'
    | 'managerOverview'
    | 'managerPutaway'
    | 'managerDocs'
    | 'managerStockGoods'
    | 'managerInventory';

export interface RoleProfile {
    key: WarehouseRole;
    name: string;
    title: string;
    account: string;
    entity: string;
    warehouse: string;
    badge: string;
    subtitle: string;
    loginNote: string;
    kpis: WarehouseKpi[];
    quicks: WarehouseQuickAction[];
    todos: Array<{ title: string; desc: string; taskId?: string }>;
    permissions: string[];
    dataScope: string[];
}

export interface TaskItem {
    id: string;
    title: string;
    sku: string;
    spec: string;
    batch: string;
    location: string;
    barcode: string;
    planQty: number;
    actualQty: number;
    unit: string;
    temp?: string;
    status: string;
    imageTone: string;
    reason?: string;
    stationDemand?: StationDemand[];
}

export interface StationDemand {
    station: string;
    route: string;
    demand: number;
    picked: number;
    shortage: number;
    marked: number;
}

export interface WarehouseTask {
    id: string;
    role: WarehouseRole;
    title: string;
    type: string;
    sourceNo: string;
    currentNo: string;
    status: TaskStatus;
    statusTone: StatusTone;
    warehouse: string;
    area: string;
    location: string;
    route?: string;
    station?: string;
    due: string;
    date: string;
    priority: string;
    skuCount: number;
    plannedQty: number;
    actualQty: number;
    diffNote: string;
    primaryAction: string;
    secondaryActions: string[];
    items: TaskItem[];
    logs: string[];
    updatedAt: string;
    submitPending?: boolean;
    submitPendingAction?: string;
    receiptNo?: string;
    closedReason?: string;
    assignedTo?: string;
}

export interface InventoryRow {
    id: string;
    title: string;
    sku: string;
    batch: string;
    zone: string;
    location: string;
    inStock: number;
    locked: number;
    available: number;
    frozen: number;
    status: string;
    statusTone: StatusTone;
    imageTone: string;
}

export interface DriverGoods {
    id: string;
    title: string;
    sku: string;
    spec: string;
    expected: number;
    actual: number;
    unit: string;
}

export interface DriverStation {
    id: string;
    index: number;
    name: string;
    address: string;
    contact: string;
    distance: string;
    deliveryQty: number;
    returnQty: number;
    status: '待配送' | '已到达' | '已完成' | '无法送达' | '退货交接中' | '退货已交接';
    statusTone: StatusTone;
    abnormalNote?: string;
    goods: DriverGoods[];
    returns: DriverGoods[];
}

export interface WarehouseDriverOrder {
    id: string;
    deliveryId: number;
    routeName: string;
    status: '待发车' | '配送中' | '已完成' | '异常' | '待回仓' | '已回仓';
    statusTone: StatusTone;
    warehouse: string;
    warehouseAddress: string;
    vehicle: string;
    contact: string;
    deliveryDate: string;
    deadline: string;
    stationCount: number | string;
    cargoCount: number | string;
    returnCount: number | string;
    distance: string;
    outboundNo: string;
    handoverNo: string;
    handoverStatus: string;
    stations: DriverStation[];
    logs: string[];
}

export interface WarehouseReturnOrder {
    id: string;
    routeName: string;
    station: string;
    status: '待返仓' | '待仓库确认' | '已完成';
    statusTone: StatusTone;
    returnQty: number;
    deliveryDate: string;
    contact: string;
    address: string;
    items: DriverGoods[];
}

export interface WarehouseManagerDocument {
    id: string;
    category: 'inbound' | 'outbound' | 'purchase';
    title: string;
    type: string;
    status: string;
    statusTone: StatusTone;
    owner: string;
    warehouse: string;
    sourceNo: string;
    qty: number;
    skuCount: number;
    operator: string;
    date: string;
    actions: string[];
}

export interface WorkMetric {
    label: string;
    value: string | number;
}

export interface ReceiverTodoSummary {
    label: '待接单' | '待扫码' | '待收货';
    value: number;
    desc: string;
    target: 'receiveArea' | 'receiveScan';
    statusFilter: '待接单' | '待收货' | '待确认收货';
}

export interface WarehouseDashboard {
    source: DashboardSource;
    profile: RoleProfile;
    kpis: WarehouseKpi[];
    todos: RoleProfile['todos'];
    tasks: WarehouseTask[];
    driverOrders: WarehouseDriverOrder[];
    returnOrders: WarehouseReturnOrder[];
    operations: string[];
    managerStatusRows: Array<{ label: string; value: number | string }>;
    receiverTodoSummary: ReceiverTodoSummary[];
}

export interface WarehouseInventoryDashboard {
    source: DashboardSource;
    rows: InventoryRow[];
    operations: string[];
}

interface WarehouseSession {
    accountId?: number;
    version?: number;
    loginAt?: number;
    source?: 'api';
    loginUsername?: string;
    loginPortalCode?: string;
    selectedRole?: WarehouseRole;
}

const ROLE_KEY = 'mall_warehouse_h5_role';
const TOKEN_KEY = 'mall_warehouse_h5_token';
const REFRESH_TOKEN_KEY = 'mall_warehouse_h5_refresh_token';
const SESSION_KEY = 'mall_warehouse_h5_session';
const PENDING_TASK_KEY = 'mall_warehouse_h5_pending_task';
const PENDING_ACTION_KEY = 'mall_warehouse_h5_pending_action';
const PENDING_TARGET_KEY = 'mall_warehouse_h5_pending_target';
const RECEIVER_STATUS_FILTER_KEY = 'mall_warehouse_h5_receiver_status_filter';

const roleMap: Record<string, WarehouseRole> = {
    receiver: 'receiver',
    buyer: 'buyer',
    picker: 'picker',
    recheck: 'recheck',
    loader: 'recheck',
    driver: 'driver',
    manager: 'manager',
    supervisor: 'manager'
};

function profile(key: WarehouseRole, name: string, title: string, quicks: WarehouseQuickAction[]): RoleProfile {
    return {
        key, name, title, account: '', entity: '', warehouse: '', badge: name, subtitle: '', loginNote: '',
        kpis: [], quicks, todos: [], permissions: [], dataScope: []
    };
}

export const roleProfiles: RoleProfile[] = [
    profile('receiver', '收货员', '收货入库工作台', [{ label: '任务列表', desc: '', target: 'tasks' }]),
    profile('buyer', '采购员', '采购协同工作台', [{ label: '任务列表', desc: '', target: 'tasks' }]),
    profile('picker', '拣货员', '出库拣货工作台', [{ label: '任务列表', desc: '', target: 'tasks' }]),
    profile('recheck', '装车员', '装车出库工作台', [{ label: '任务列表', desc: '', target: 'tasks' }]),
    profile('driver', '司机', '司机配送工作台', [{ label: '配送任务', desc: '', target: 'tasks' }]),
    profile('manager', '仓库主管', '仓库主管', [
        { label: '任务总览', desc: '', target: 'managerOverview' },
        { label: '库存查询', desc: '', target: 'managerStockGoods' }
    ])
];

export const roleTabs = roleProfiles.map((role) => ({ value: role.key, label: role.name }));

export function normalizeRole(role: unknown): WarehouseRole {
    return roleMap[String(role || '')] || 'manager';
}

export function roleFromCode(code?: string): WarehouseRole | undefined {
    const map: Record<string, WarehouseRole> = {
        wms_receiver: 'receiver', wms_buyer: 'buyer', wms_picker: 'picker',
        wms_loader: 'recheck', wms_driver: 'driver', wms_supervisor: 'manager', wms_h5_manager: 'manager'
    };
    return code ? map[code.toLowerCase()] : undefined;
}

export function getCurrentRole(): WarehouseRole {
    const saved = normalizeRole(uni.getStorageSync(ROLE_KEY));
    uni.setStorageSync(ROLE_KEY, saved);
    return saved;
}

export function setCurrentRole(role: LegacyWarehouseRole) {
    uni.setStorageSync(ROLE_KEY, normalizeRole(role));
}

export function setWarehouseSession(token: string, meta: Record<string, unknown> = {}) {
    setToken(token);
    uni.setStorageSync(SESSION_KEY, { version: 2, loginAt: Date.now(), source: 'api', ...meta });
}

export function getWarehouseSession(): WarehouseSession {
    const session = uni.getStorageSync(SESSION_KEY) as WarehouseSession;
    return session && typeof session === 'object' ? session : {};
}

export function hasWarehouseSession() {
    const token = uni.getStorageSync(TOKEN_KEY);
    const session = getWarehouseSession();
    return Boolean(token && session && session.loginAt);
}

export function logoutWarehouse() {
    clearWarehouseSession();
}

export function clearWarehouseSession() {
    uni.removeStorageSync(TOKEN_KEY);
    uni.removeStorageSync(REFRESH_TOKEN_KEY);
    uni.removeStorageSync(ROLE_KEY);
    uni.removeStorageSync(SESSION_KEY);
    uni.removeStorageSync(PENDING_TASK_KEY);
    uni.removeStorageSync(PENDING_ACTION_KEY);
    uni.removeStorageSync(PENDING_TARGET_KEY);
    cachedApiTasks = [];
    cachedApiDriverOrders = [];
}

export function getRoleProfile(role: WarehouseRole = getCurrentRole()) {
    const base = roleProfiles.find((item) => item.key === role) || roleProfiles[0];
    const session = getWarehouseSession();
    return { ...base, account: session.loginUsername || '' };
}

export function canViewInventory(role: WarehouseRole) {
    return role === 'manager';
}

export function getAllTasks() {
    return apiTaskCache().map((task) => ({ ...task, items: task.items.map((item) => ({ ...item })) }));
}

export function getVisibleTasks(role: WarehouseRole = getCurrentRole()) {
    const tasks = sortWarehouseTasks(getAllTasks());
    if (role === 'manager') return tasks;
    return tasks.filter((task) => task.role === role);
}

export function findTask(id: string) {
    return getAllTasks().find((task) => task.id === id || task.currentNo === id || task.sourceNo === id);
}

export function getFirstTaskForTarget(role: WarehouseRole, target: WarehouseActionTarget | string) {
    const tasks = getVisibleTasks(role);
    if (target === 'receiveArea') return tasks.find((task) => task.status === '待接单') || tasks[0];
    if (target === 'receiveScan' || target === 'receiveQuality') return tasks.find((task) => /待收货|收货中|待确认收货/.test(task.status)) || tasks[0];
    if (target === 'pickWork') return tasks.find((task) => /待拣货|拣货中/.test(task.status)) || tasks[0];
    if (target === 'pickShortage') return tasks.find((task) => /履约缺货/.test(task.status) || getTaskShortageQty(task) > 0) || tasks[0];
    if (target === 'recheckWork' || target === 'loadingReceipt') return tasks.find((task) => /待装车|已装车待出库|已出库/.test(task.status)) || tasks[0];
    if (target === 'managerPutaway') return tasks.find((task) => task.id.startsWith('PUT')) || tasks[0];
    return tasks[0];
}

export function sortWarehouseTasks(tasks: WarehouseTask[]) {
    return [...tasks].sort((a, b) => {
        const aWeight = taskSortWeight(a);
        const bWeight = taskSortWeight(b);
        if (aWeight !== bWeight) return aWeight - bWeight;
        if (a.statusTone !== b.statusTone) return toneSortWeight(a.statusTone) - toneSortWeight(b.statusTone);
        return String(b.updatedAt || b.due || b.date || '').localeCompare(String(a.updatedAt || a.due || a.date || ''));
    });
}

function taskSortWeight(task: WarehouseTask) {
    if (task.submitPending || /提交结果待确认/.test(task.status)) return 0;
    if (task.statusTone === 'red' || /异常|缺货|差异/.test(`${task.status}${task.diffNote}`)) return 1;
    if (/待确认|已装车待出库|待回仓/.test(task.status)) return 2;
    if (/中|收货中|拣货中|配送中/.test(task.status)) return 3;
    if (/待|草稿/.test(task.status)) return 4;
    if (/已完成|已收货|已上架|已拣货|已装车|已出库|已关闭/.test(task.status)) return 8;
    return 5;
}

function toneSortWeight(tone: StatusTone) {
    const map: Record<StatusTone, number> = { red: 0, amber: 1, blue: 2, green: 3, gray: 4 };
    return map[tone] ?? 9;
}

export function setPendingTarget(target: WarehouseActionTarget | string, taskId?: string) {
    uni.setStorageSync(PENDING_TARGET_KEY, target);
    if (taskId) uni.setStorageSync(PENDING_TASK_KEY, taskId);
    else uni.removeStorageSync(PENDING_TASK_KEY);
}

export function consumePendingTarget() {
    const target = uni.getStorageSync(PENDING_TARGET_KEY) as string;
    const taskId = uni.getStorageSync(PENDING_TASK_KEY) as string;
    uni.removeStorageSync(PENDING_TARGET_KEY);
    uni.removeStorageSync(PENDING_TASK_KEY);
    return { target, taskId };
}

export function setPendingReceiverStatusFilter(status: ReceiverTodoSummary['statusFilter']) {
    uni.setStorageSync(RECEIVER_STATUS_FILTER_KEY, status);
}

export function consumePendingReceiverStatusFilter() {
    const status = uni.getStorageSync(RECEIVER_STATUS_FILTER_KEY) as ReceiverTodoSummary['statusFilter'] | '';
    uni.removeStorageSync(RECEIVER_STATUS_FILTER_KEY);
    return status;
}

export function getRoleMetrics(role: WarehouseRole): WorkMetric[] {
    return designKpis(role, getVisibleTasks(role), getDriverOrders()).map((item) => ({ label: item.label, value: item.value }));
}

export async function loadWarehouseDashboard(role: WarehouseRole = getCurrentRole()): Promise<WarehouseDashboard> {
    cachedApiTasks = [];
    cachedApiDriverOrders = [];
    return loadDashboardFromApi(role);
}

export async function loadWarehouseInventory(): Promise<WarehouseInventoryDashboard> {
    const stocks = await pageInventories({ pageNum: 1, pageSize: 30 });
    const rows = stocks.list.map((row, index) => inventoryFromApi(row, index));
    return { source: 'api', rows, operations: [] };
}

function emptyDashboard(role: WarehouseRole): WarehouseDashboard {
    const profile = getRoleProfile(role);
    return {
        source: 'api', profile, kpis: [], todos: [], tasks: [], driverOrders: [], returnOrders: [],
        operations: [], managerStatusRows: [], receiverTodoSummary: []
    };
}

async function loadDashboardFromApi(role: WarehouseRole): Promise<WarehouseDashboard> {
    const query = { pageNum: 1, pageSize: 10 };
    const options = {};
    const dashboard = emptyDashboard(role);

    if (role === 'receiver') {
        const inbound = await loadAllInboundOrders(options);
        const inboundItemsResult = await loadReceiverInboundItems(inbound.list, options);
        if (!inboundItemsResult.ok) throw new Error('入库明细加载失败');
        const receiverItems = inboundItemsResult.itemsMap;
        const inboundTotal = pageTotal(inbound);
        const tasks = sortWarehouseTasks(inbound.list.map((row, index) => inboundToTask(row, index, receiverItems.get(row.id) || [])));
        rememberApiTasks(tasks);
        return {
            ...dashboard,
            source: 'api',
            kpis: buildReceiverKpis(inboundTotal, inbound.list, receiverItems),
            todos: buildTodosFromTasks(role, tasks, []),
            tasks,
            operations: [],
            receiverTodoSummary: buildReceiverTodoSummary(tasks)
        };
    }

    if (role === 'buyer') {
        const inbound = await pageInboundOrders(query, options);
        const tasks = sortWarehouseTasks(inbound.list.map((row, index) => inboundToBuyerTask(row, index)));
        rememberApiTasks(tasks);
        return {
            ...dashboard,
            source: 'api',
            kpis: [
                { value: tasks.filter((row) => /待送货|到仓|待采购确认|待确认/.test(row.status)).length || inbound.total || tasks.length, label: '到仓跟踪', target: 'tasks' },
                { value: tasks.filter((row) => /已到仓|已收货|待采购确认/.test(row.status)).length, label: '入库回执', target: 'tasks' },
                { value: countRiskTasks(tasks), label: '差异确认', target: 'tasks' }
            ],
            todos: buildTodosFromTasks(role, tasks, []),
            tasks,
            operations: []
        };
    }

    if (role === 'picker') {
        const picks = await pagePickTasks(query, options);
        const details = await Promise.all(picks.list.map((row) => getWmsTaskDetail('PICK', row.id, options)));
        const tasks = sortWarehouseTasks(picks.list.map((row, index) => pickToTask(row, index, details[index])));
        rememberApiTasks(tasks);
        return {
            ...dashboard,
            source: 'api',
            kpis: [
                { value: picks.total || tasks.length, label: '拣货任务', target: 'tasks' },
                { value: sumTaskPlannedQty(tasks), label: '应拣件数', target: 'tasks' },
                { value: tasks.reduce((sum, item) => sum + Math.max(0, item.plannedQty - item.actualQty), 0), label: '缺货差异', target: 'tasks' }
            ],
            todos: buildTodosFromTasks(role, tasks, []),
            tasks,
            operations: []
        };
    }

    if (role === 'recheck') {
        const deliveries = await pageDeliveryOrders(query, options);
        const routes = await Promise.all(deliveries.list.map((row) => getWmsDeliveryRoute(row.id, options)));
        const tasks = sortWarehouseTasks(deliveries.list.map((row, index) => deliveryToTask(row, index, routes[index])));
        rememberApiTasks(tasks);
        return {
            ...dashboard,
            source: 'api',
            kpis: [
                { value: deliveries.total || tasks.length, label: '待装车单', target: 'tasks' },
                { value: sumTaskPlannedQty(tasks), label: '待装数量', target: 'tasks' },
                { value: tasks.filter((row) => /待确认出库|已装车待出库/.test(row.status)).length, label: '待确认出库', target: 'tasks' }
            ],
            todos: buildTodosFromTasks(role, tasks, []),
            tasks,
            operations: []
        };
    }

    if (role === 'driver') {
        const [deliveries, workbench, returns] = await Promise.all([
            pageDeliveryOrders(query, options),
            getWmsWorkbench(undefined, options),
            pageReturnHandovers(query, options)
        ]);
        const routes = await Promise.all(deliveries.list.map((row) => getWmsDeliveryRoute(row.id, options)));
        const driverOrders = deliveries.list.map((row, index) => deliveryToDriverOrder(row, index, routes[index]));
        rememberApiDriverOrders(driverOrders);
        const returnOrders = returns.list.map(returnToWarehouseOrder);
        rememberApiReturnOrders(returnOrders);
        return {
            ...dashboard,
            source: 'api',
            kpis: [
                { value: deliveries.total || driverOrders.length, label: '今日线路', target: 'tasks' },
                { value: routes.reduce((sum, route) => sum + Number(route.cargoCount || 0), 0), label: '配送件数', target: 'tasks' },
                { value: workbench.pendingReturn, label: '待取退货', target: 'tasks' }
            ],
            todos: buildDriverTodos(driverOrders, returnOrders),
            driverOrders,
            returnOrders,
            operations: []
        };
    }

    if (role === 'manager') {
        const [inbound, putaway, picks, deliveries, stocks, workbench] = await Promise.all([
            pageInboundOrders(query, options),
            pagePutawayTasks(query, options),
            pagePickTasks(query, options),
            pageDeliveryOrders(query, options),
            pageInventories(query, options),
            getWmsWorkbench(undefined, options)
        ]);
        const [pickDetails, routes] = await Promise.all([
            Promise.all(picks.list.map((row) => getWmsTaskDetail('PICK', row.id, options))),
            Promise.all(deliveries.list.map((row) => getWmsDeliveryRoute(row.id, options)))
        ]);
        const inboundTasks = inbound.list.map((row, index) => inboundToTask(row, index));
        const putawayTasks = putaway.list.map((row, index) => putawayToTask(row, index));
        const pickTasks = picks.list.map((row, index) => pickToTask(row, index, pickDetails[index]));
        const deliveryTasks = deliveries.list.map((row, index) => deliveryToTask(row, index, routes[index]));
        const tasks = sortWarehouseTasks([...inboundTasks, ...putawayTasks, ...pickTasks, ...deliveryTasks]);
        rememberApiTasks(tasks);
        return {
            ...dashboard,
            source: 'api',
            kpis: [
                { value: inbound.total || inboundTasks.length, label: '入库单', target: 'tasks' },
                { value: deliveries.total || deliveryTasks.length, label: '出库单', target: 'tasks' },
                { value: workbench.pendingInbound, label: '采购待处理', target: 'tasks' }
            ],
            todos: buildTodosFromTasks(role, tasks, []),
            tasks,
            managerStatusRows: [
                { label: '待收货', value: inbound.total || inboundTasks.length },
                { label: '待上架', value: putaway.total || putawayTasks.length },
                { label: '待拣货', value: picks.total || pickTasks.length },
                { label: '待装车', value: deliveries.total || deliveryTasks.length },
                { label: '待回仓', value: workbench.pendingReturn },
                { label: '待确认库存', value: stocks.list.filter((row) => Number(row.frozenQty || 0) > 0 || Number(row.availableQty || 0) <= 0).length },
                { label: '已完成', value: tasks.filter((item) => /已/.test(item.status)).length }
            ],
            operations: []
        };
    }

    return dashboard;
}

function pageHasRows(page: { total?: number; list?: unknown[] }) {
    return Boolean((Number(page.total) || 0) > 0 || (Array.isArray(page.list) && page.list.length > 0));
}

function pageTotal(page: { total?: number; list?: unknown[] }) {
    const total = Number(page.total);
    return Number.isFinite(total) ? total : (page.list || []).length;
}

async function loadAllInboundOrders(options: { silent: boolean }, query: Record<string, string | number | undefined> = {}) {
    return loadAllPages((pageNum, pageSize) => pageInboundOrders({ ...query, pageNum, pageSize }, options));
}

async function loadReceiverInboundItems(inboundOrders: InboundOrderDTO[], options: { silent: boolean }) {
    if (inboundOrders.length === 0) {
        return { itemsMap: new Map<number, InboundItemDTO[]>(), ok: true };
    }
    const inboundItemsResult = await loadInboundItemsForOrders(inboundOrders, options);
    if (inboundItemsResult.failedCount === 0) {
        return { itemsMap: inboundItemsResult.itemsMap, ok: true };
    }

    const allItemsResult = await loadAllInboundItems(options);
    if (allItemsResult.ok) {
        return {
            itemsMap: groupInboundItemsByOrder(allItemsResult.items, inboundOrders),
            ok: true
        };
    }
    return { itemsMap: inboundItemsResult.itemsMap, ok: false };
}

async function loadInboundItemsForOrders(inboundOrders: InboundOrderDTO[], options: { silent: boolean }) {
    const entries = await Promise.all(inboundOrders.map(async (order) => {
        try {
            const page = await pageInboundItems({ pageNum: 1, pageSize: 200, inboundId: order.id }, options);
            return { orderId: order.id, list: page.list || [], ok: true };
        } catch (error) {
            console.debug('[warehouse-h5] 入库明细接口降级估算数量', order.inboundNo || order.id, error);
            return { orderId: order.id, list: [] as InboundItemDTO[], ok: false };
        }
    }));
    return {
        itemsMap: new Map<number, InboundItemDTO[]>(entries.map((entry) => [entry.orderId, entry.list])),
        failedCount: entries.filter((entry) => !entry.ok).length
    };
}

async function loadAllInboundItems(options: { silent: boolean }) {
    try {
        const page = await loadAllPages((pageNum, pageSize) => pageInboundItems({ pageNum, pageSize }, options));
        return { items: page.list || [], ok: true };
    } catch (error) {
        console.debug('[warehouse-h5] 入库明细全量接口降级', error);
        return { items: [] as InboundItemDTO[], ok: false };
    }
}

async function loadAllPages<T>(loader: (pageNum: number, pageSize: number) => Promise<PageResult<T>>): Promise<PageResult<T>> {
    const pageSize = 200;
    const firstPage = await loader(1, pageSize);
    const firstList = firstPage.list || [];
    const total = pageTotal(firstPage);
    const pageCount = Math.ceil(total / pageSize);
    if (pageCount <= 1) {
        return { total, list: firstList };
    }

    const rest: T[] = [];
    for (let pageNum = 2; pageNum <= pageCount; pageNum += 1) {
        const page = await loader(pageNum, pageSize);
        rest.push(...(page.list || []));
    }
    return { total, list: [...firstList, ...rest] };
}

function groupInboundItemsByOrder(allItems: InboundItemDTO[], orders: InboundOrderDTO[]) {
    const itemsMap = new Map<number, InboundItemDTO[]>();
    const orderIds = new Set(orders.map((order) => order.id));
    allItems.forEach((item) => {
        if (!orderIds.has(item.inboundId)) return;
        const current = itemsMap.get(item.inboundId) || [];
        if (!current.some((row) => row.id === item.id)) {
            itemsMap.set(item.inboundId, [...current, item]);
        }
    });
    return itemsMap;
}

function buildReceiverKpis(total: number, orders: InboundOrderDTO[], itemsMap: Map<number, InboundItemDTO[]>): WarehouseKpi[] {
    const detailQty = Array.from(itemsMap.values()).flat().reduce((sum, row) => sum + Number(row.expectedQty || 0), 0);
    return [
        { value: total, label: '收货单据', target: 'tasks' },
        { value: detailQty, label: '商品件数', target: 'tasks' },
        { value: countReceiverRiskOrders(orders, itemsMap), label: '异常单', target: 'tasks' }
    ];
}

function countReceiverRiskOrders(orders: InboundOrderDTO[], itemsMap: Map<number, InboundItemDTO[]>) {
    return orders.filter((order) => {
        const status = inboundStatus(order.status);
        if (Number(order.status || 0) >= 50) return true;
        const rows = itemsMap.get(order.id) || [];
        if (/异常|质检/.test(status)) return true;
        if (rows.some((row) => Number(row.rejectedQty || 0) + Number(row.damagedQty || 0) > 0)) return true;
        if (/收货中|待确认收货/.test(status) && rows.some((row) => Number(row.expectedQty || 0) > Number(row.receivedQty || 0))) return true;
        return false;
    }).length;
}

function designKpis(role: WarehouseRole, tasks: WarehouseTask[], driverOrders: WarehouseDriverOrder[] = getDriverOrders(), returnOrders: WarehouseReturnOrder[] = getReturnOrders()): WarehouseKpi[] {
    if (role === 'receiver') {
        return [
            { value: tasks.length, label: '收货单据', target: 'tasks' },
            { value: sumTaskPlannedQty(tasks), label: '商品件数', target: 'tasks' },
            { value: countRiskTasks(tasks), label: '异常单', target: 'tasks' }
        ];
    }
    if (role === 'buyer') {
        return [
            { value: tasks.filter((row) => row.status === '待采购审核').length, label: '待采购审核', target: 'tasks' },
            { value: tasks.filter((row) => row.status === '草稿').length, label: '采购草稿', target: 'tasks' },
            { value: tasks.filter((row) => /驳回|关闭/.test(row.status + row.diffNote)).length, label: '已驳回/已关闭', target: 'tasks' }
        ];
    }
    if (role === 'picker') {
        return [
            { value: tasks.length, label: '拣货任务', target: 'tasks' },
            { value: sumTaskPlannedQty(tasks), label: '应拣件数', target: 'tasks' },
            { value: tasks.reduce((sum, row) => sum + Math.max(0, row.plannedQty - row.actualQty), 0), label: '缺货差异', target: 'tasks' }
        ];
    }
    if (role === 'recheck') {
        return [
            { value: tasks.length, label: '待装车单', target: 'tasks' },
            { value: sumTaskPlannedQty(tasks), label: '待装数量', target: 'tasks' },
            { value: tasks.filter((row) => /待确认出库|已装车待出库/.test(row.status)).length, label: '待确认出库', target: 'tasks' }
        ];
    }
    if (role === 'driver') {
        return [
            { value: driverOrders.length, label: '今日线路', target: 'tasks' },
            { value: driverOrders.reduce((sum, row) => sum + (Number(row.cargoCount) || 0), 0), label: '配送件数', target: 'tasks' },
            { value: returnOrders.reduce((sum, row) => sum + row.returnQty, 0), label: '待取退货', target: 'tasks' }
        ];
    }
    return [
        { value: tasks.filter((row) => row.role === 'receiver' || row.type.includes('入库')).length, label: '入库单', target: 'tasks' },
        { value: tasks.filter((row) => row.role === 'picker' || row.role === 'recheck' || row.type.includes('出库')).length, label: '出库单', target: 'tasks' },
        { value: getVisibleTasks('buyer').filter((row) => /待|草稿|确认|审核/.test(row.status)).length, label: '采购待处理', target: 'tasks' }
    ];
}

function buildTodosFromTasks(role: WarehouseRole, tasks: WarehouseTask[], fallback: RoleProfile['todos']) {
    const visible = sortWarehouseTasks(tasks).filter((row) => !/已关闭|已完成|已收货|已上架|已拣货|已出库/.test(row.status)).slice(0, 3);
    if (!visible.length) return fallback;
    return visible.map((row) => ({
        title: `${row.currentNo} · ${row.status}`,
        desc: `${row.warehouse} / ${row.route || row.location}，${row.skuCount} SKU，${row.diffNote}`,
        taskId: row.id
    }));
}

function buildReceiverTodoSummary(tasks: WarehouseTask[]): ReceiverTodoSummary[] {
    const summary: ReceiverTodoSummary[] = [
        {
            label: '待接单',
            value: tasks.filter((row) => row.status === '待接单').length,
            desc: '等待收货员接单',
            target: 'receiveArea',
            statusFilter: '待接单'
        },
        {
            label: '待扫码',
            value: tasks.filter((row) => row.status === '待收货').length,
            desc: '等待扫码库位/商品',
            target: 'receiveScan',
            statusFilter: '待收货'
        },
        {
            label: '待收货',
            value: tasks.filter((row) => /收货中|待确认收货/.test(row.status)).length,
            desc: '收货中待确认',
            target: 'receiveScan',
            statusFilter: '待确认收货'
        }
    ];
    return summary.filter((item) => item.value > 0);
}

function buildDriverTodos(driverOrders: WarehouseDriverOrder[], returnOrders: WarehouseReturnOrder[]) {
    const orders = driverOrders.slice(0, 2).map((row) => ({
        title: `${row.id} · ${row.status}`,
        desc: `${row.routeName}，${row.stationCount} 个自提点，${row.cargoCount} 件待配送`,
        taskId: row.id
    }));
    const returns = returnOrders.length
        ? [{
            title: `${returnOrders.length} 单退货待回仓`,
            desc: `退货 ${returnOrders.reduce((sum, row) => sum + row.returnQty, 0)} 件，完成配送后发起回仓交接`,
            taskId: returnOrders[0].id
        }]
        : [];
    return [...orders, ...returns].slice(0, 3);
}

function buildManagerStatusRowsFromTasks(tasks: WarehouseTask[], stockCount = 0) {
    return [
        { label: '待收货', value: tasks.filter((row) => row.role === 'receiver' && /待接单|待收货|收货中|待确认收货/.test(row.status)).length },
        { label: '待上架', value: tasks.filter((row) => row.role === 'manager' && /上架|待处理/.test(row.type + row.status)).length },
        { label: '待拣货', value: tasks.filter((row) => row.role === 'picker' && /待拣货|拣货中/.test(row.status)).length },
        { label: '待装车', value: tasks.filter((row) => row.role === 'recheck' && /待装车|待确认出库|已装车待出库/.test(row.status)).length },
        { label: '待回仓', value: tasks.filter((row) => /回仓|退货|待回仓/.test(row.type + row.status)).length },
        { label: '待确认库存', value: stockCount },
        { label: '已完成', value: tasks.filter((row) => /已完成|已上架|已出库|已回仓|已收货|已拣货/.test(row.status)).length }
    ];
}

function sumTaskPlannedQty(tasks: WarehouseTask[]) {
    return tasks.reduce((sum, row) => sum + Number(row.plannedQty || 0), 0);
}

function countRiskTasks(tasks: WarehouseTask[]) {
    return tasks.filter((row) => row.statusTone === 'red' || /差异|异常|缺货|待确认/.test(row.diffNote + row.status)).length;
}

function inboundToTask(row: InboundOrderDTO, _index: number, inboundItems: InboundItemDTO[] = []): WarehouseTask {
    const status = inboundStatus(row.status);
    const primaryAction = status === '待接单'
        ? '接单'
        : status === '待确认收货'
            ? '确认收货'
            : status === '已收货'
                ? '查看入库回执'
                : '扫码收货';
    const secondaryActions = status === '已收货'
        ? ['查看入库回执']
        : ['扫码收货', '上传质检', '差异原因', '查看入库回执'];
    const detailItems = inboundItems.map((detail) => item(
            detail.snapshot?.productName || detail.snapshot?.skuName || EMPTY,
            detail.snapshot?.skuNo || String(detail.skuId),
            detail.snapshot?.specText || EMPTY,
            detail.batchNo || EMPTY,
            detail.snapshot?.locationName || EMPTY,
            detail.snapshot?.barcode || EMPTY,
            Number(detail.expectedQty || 0),
            Number(detail.receivedQty || 0),
            detail.snapshot?.unitName || '件', EMPTY, 'teal'
        ));
    return task(
        row.inboundNo || String(row.id),
        'receiver',
        status === '待接单' ? '采购入库待接单' : '采购入库收货任务',
        '采购入库',
        row.sourceNo || EMPTY,
        status,
        statusTone(status),
        EMPTY,
        EMPTY,
        EMPTY,
        EMPTY,
        EMPTY,
        primaryAction,
        secondaryActions,
        detailItems,
        { date: row.createTime || EMPTY, updatedAt: row.receiveTime || row.createTime || EMPTY }
    );
}

function inboundToBuyerTask(row: InboundOrderDTO, _index: number): WarehouseTask {
    const status = buyerInboundStatus(row.status, false);
    const primaryAction = status === '待采购确认'
        ? '差异确认'
        : /已到仓|已收货/.test(status)
            ? '查看入库回执'
            : '到仓跟踪';
    const secondaryActions = status === '待采购确认'
        ? ['查看入库回执', '差异确认']
        : ['到仓跟踪', '查看入库回执'];
    const taskRow = task(
        row.inboundNo || String(row.id),
        'buyer',
        '采购到仓跟踪',
        '采购到仓',
        row.sourceNo || row.inboundNo || EMPTY,
        status,
        statusTone(status),
        EMPTY,
        EMPTY,
        row.inboundNo || EMPTY,
        EMPTY,
        EMPTY,
        primaryAction,
        secondaryActions,
        [],
        { date: row.createTime || EMPTY, updatedAt: row.receiveTime || row.createTime || EMPTY }
    );
    return {
        ...taskRow,
        diffNote: EMPTY
    };
}

function pickToTask(row: PickTaskDTO, _index: number, detail?: WmsTaskDetailDTO): WarehouseTask {
    const status = pickStatus(row.status);
    const plannedQty = Number(row.requiredQty || 0);
    const shortageQty = Number(row.shortageQty || 0);
    const actualQty = Number(row.actualQty || 0);
    const primaryAction = status === '已拣货' ? '查看记录' : status === '待拣货' ? '开始拣货' : '完成拣货';
    const secondaryActions = status === '已拣货' ? ['查看拣货记录'] : ['扫描条码', '记录履约缺货', '保存进度'];
    return task(
        row.pickNo || String(row.id),
        'picker',
        '社区团购拣货任务',
        '出库拣货',
        EMPTY,
        status,
        statusTone(shortageQty > 0 ? '履约缺货' : status),
        detail?.lineName || EMPTY,
        EMPTY,
        EMPTY,
        EMPTY,
        shortageQty > 0 ? '缺货' : EMPTY,
        primaryAction,
        secondaryActions,
        (detail?.items || []).map((detailItem) => item(
            detailItem.snapshot?.productName || detailItem.snapshot?.skuName || EMPTY,
            detailItem.snapshot?.skuNo || String(detailItem.skuId),
            detailItem.snapshot?.specText || EMPTY,
            detailItem.batchNo || EMPTY,
            detailItem.snapshot?.locationName || EMPTY,
            detailItem.snapshot?.barcode || EMPTY,
            detailItem.plannedQty,
            detailItem.actualQty,
            detailItem.snapshot?.unitName || '件',
            EMPTY,
            'green'
        )),
        { warehouse: detail?.warehouseName || EMPTY, date: detail?.createTime || EMPTY, updatedAt: detail?.completeTime || detail?.createTime || EMPTY }
    );
}

function putawayToTask(row: PutawayTaskDTO, _index: number): WarehouseTask {
    const status = row.status >= 30 ? '已上架' : '待处理';
    const primaryAction = status === '已上架' ? '查看记录' : '确认上架';
    const secondaryActions = status === '已上架' ? ['查看上架记录'] : ['填写库位数量', '转派任务', '关闭任务'];
    return task(
        row.putawayNo || String(row.id),
        'manager',
        '收货完成待上架',
        '上架任务',
        String(row.inboundId || EMPTY),
        status,
        statusTone(status),
        EMPTY,
        EMPTY,
        row.snapshot?.locationName || EMPTY,
        EMPTY,
        EMPTY,
        primaryAction,
        secondaryActions,
        [
            item(row.snapshot?.productName || row.snapshot?.skuName || EMPTY, row.snapshot?.skuNo || String(row.skuId), row.snapshot?.specText || EMPTY, EMPTY, row.snapshot?.locationName || EMPTY, row.snapshot?.barcode || EMPTY, Number(row.putawayQty || 0), Number(row.actualQty || 0), row.snapshot?.unitName || '件', EMPTY, 'amber')
        ]
    );
}

function deliveryToTask(row: DeliveryOrderDTO, _index: number, route?: WmsDeliveryRouteDTO): WarehouseTask {
    const status = deliveryStatus(row.status);
    const taskStatus = status === '待发车' ? '待装车' : status === '配送中' ? '已出库' : '已完成';
    const primaryAction = taskStatus === '待装车' ? '装车' : '查看装车回执';
    const secondaryActions = taskStatus === '待装车' ? ['查看装车明细', '确认出库'] : ['查看装车明细', '查看装车回执'];
    return task(
        row.deliveryNo || String(row.id),
        'recheck',
        '配送出库装车任务',
        '出库配送',
        EMPTY,
        taskStatus,
        statusTone(status),
        route?.lineName || EMPTY,
        EMPTY,
        EMPTY,
        row.deliveryDate || EMPTY,
        EMPTY,
        primaryAction,
        secondaryActions,
        (route?.items || []).map((detailItem) => item(detailItem.snapshot?.productName || detailItem.snapshot?.skuName || EMPTY, detailItem.snapshot?.skuNo || String(detailItem.skuId), detailItem.snapshot?.specText || EMPTY, EMPTY, EMPTY, detailItem.snapshot?.barcode || EMPTY, detailItem.plannedQty, detailItem.actualQty, detailItem.snapshot?.unitName || '件', EMPTY, 'blue')),
        { warehouse: route?.warehouseName || EMPTY, date: row.deliveryDate || EMPTY, assignedTo: route?.driverName }
    );
}

function deliveryToDriverOrder(row: DeliveryOrderDTO, _index: number, route: WmsDeliveryRouteDTO): WarehouseDriverOrder {
    const status = deliveryStatus(row.status);
    return {
        id: String(row.id),
        deliveryId: row.id,
        routeName: route.lineName || EMPTY,
        status,
        statusTone: statusTone(status),
        warehouse: route.warehouseName || EMPTY,
        warehouseAddress: EMPTY,
        vehicle: route.vehicleNo || EMPTY,
        contact: route.driverMobile || EMPTY,
        deliveryDate: row.deliveryDate || EMPTY,
        deadline: EMPTY,
        cargoCount: route.cargoCount || 0,
        stationCount: route.stations.length,
        returnCount: 0,
        distance: EMPTY,
        outboundNo: EMPTY,
        handoverNo: EMPTY,
        handoverStatus: EMPTY,
        stations: route.stations.map((station) => ({
            id: String(station.id),
            index: Number(station.deliverySort || 0),
            name: station.snapshot?.stationName || EMPTY,
            address: station.snapshot?.stationAddress || EMPTY,
            contact: [station.snapshot?.stationContactName, station.snapshot?.stationContactMobile].filter(Boolean).join(' ') || EMPTY,
            distance: EMPTY,
            deliveryQty: route.items.filter((item) => item.stationId === station.stationId).reduce((sum, item) => sum + Number(item.actualQty || 0), 0),
            returnQty: 0,
            status: deliveryStationStatus(station.status),
            statusTone: statusTone(deliveryStationStatus(station.status)),
            abnormalNote: station.remark,
            goods: route.items.filter((item) => item.stationId === station.stationId).map((itemRow) => ({ id: String(itemRow.id), title: itemRow.snapshot?.productName || itemRow.snapshot?.skuName || EMPTY, sku: itemRow.snapshot?.skuNo || String(itemRow.skuId), spec: itemRow.snapshot?.specText || EMPTY, expected: itemRow.plannedQty, actual: itemRow.actualQty, unit: itemRow.snapshot?.unitName || '件' })),
            returns: []
        })),
        logs: []
    };
}

function inventoryFromApi(row: InventoryDTO, index: number): InventoryRow {
    const status = inventoryStatus(row);
    return inventory(
        String(row.id || index),
        row.snapshot?.productName || row.snapshot?.skuName || EMPTY,
        row.snapshot?.skuNo || String(row.skuId),
        row.batchNo || EMPTY,
        EMPTY,
        row.snapshot?.locationName || EMPTY,
        Number(row.inStockQty || 0),
        Number(row.lockedQty || 0),
        Number(row.availableQty || 0),
        Number(row.frozenQty || 0),
        status,
        statusTone(status),
        'green'
    );
}

function returnToWarehouseOrder(row: ReturnHandoverDTO): WarehouseReturnOrder {
    return {
        id: row.returnNo || String(row.id),
        routeName: EMPTY,
        station: row.snapshot?.stationName || EMPTY,
        status: row.status >= 40 ? '已完成' : row.status >= 20 ? '待仓库确认' : '待返仓',
        statusTone: statusTone(row.status >= 40 ? '已完成' : '待回仓'),
        returnQty: Number(row.returnQty || 0),
        deliveryDate: row.createTime || EMPTY,
        contact: [row.snapshot?.stationContactName, row.snapshot?.stationContactMobile].filter(Boolean).join(' ') || EMPTY,
        address: row.snapshot?.stationAddress || EMPTY,
        items: [{
            id: String(row.id),
            title: row.snapshot?.productName || row.snapshot?.skuName || EMPTY,
            sku: row.snapshot?.skuNo || String(row.skuId),
            spec: row.snapshot?.specText || EMPTY,
            expected: Number(row.returnQty || 0),
            actual: Number(row.returnQty || 0),
            unit: row.snapshot?.unitName || '件'
        }]
    };
}

function inventoryStatus(row: InventoryDTO) {
    if (Number(row.frozenQty || 0) > 0) return '待确认库存';
    if (Number(row.availableQty || 0) <= 0 && Number(row.inStockQty || 0) > 0) return '待上架';
    if (Number(row.lockedQty || 0) > 0) return '已锁定';
    return '可售';
}

function inboundStatus(status?: number): TaskStatus {
    if (status === STATUS_CODES.WMS_INBOUND_ORDER.RECEIVING) return '待确认收货';
    if (status !== undefined && status >= STATUS_CODES.WMS_INBOUND_ORDER.WAIT_PUTAWAY) return '已收货';
    if (status !== undefined && status >= STATUS_CODES.WMS_INBOUND_ORDER.WAIT_RECEIVE) return '收货中';
    return '待接单';
}

function buyerInboundStatus(status?: number, hasDiff = false): TaskStatus {
    if (hasDiff) return '待采购确认';
    if (status && status >= 30) return '已到仓';
    if (status && status >= 20) return '待送货';
    return '待送货';
}

function pickStatus(status?: number): TaskStatus {
    if (status === STATUS_CODES.WMS_PICK_TASK.DIFFERENCE) return '待记录履约缺货';
    if (status !== undefined && status >= STATUS_CODES.WMS_PICK_TASK.PICKED) return '已拣货';
    if (status !== undefined && status >= STATUS_CODES.WMS_PICK_TASK.PICKING) return '拣货中';
    return '待拣货';
}

function deliveryStatus(status?: number): WarehouseDriverOrder['status'] {
    if (status === STATUS_CODES.WMS_DELIVERY_ORDER.EXCEPTION) return '异常';
    if (status === STATUS_CODES.WMS_DELIVERY_ORDER.COMPLETED) return '已完成';
    if (status === STATUS_CODES.WMS_DELIVERY_ORDER.DELIVERING) return '配送中';
    return '待发车';
}

function deliveryStationStatus(status?: number): DriverStation['status'] {
    if (status === STATUS_CODES.WMS_DELIVERY_STATION.ARRIVED) return '已到达';
    if (status === STATUS_CODES.WMS_DELIVERY_STATION.COMPLETED) return '已完成';
    if (status === STATUS_CODES.WMS_DELIVERY_STATION.UNABLE_DELIVERY) return '无法送达';
    return '待配送';
}

export function getTaskShortageQty(task: WarehouseTask) {
    return task.items.reduce((sum, item) => sum + Math.max(0, item.planQty - item.actualQty), 0);
}

export function getDriverOrders() {
    return apiDriverOrderCache().map((order) => ({
        ...order,
        stations: order.stations.map((station) => ({ ...station })),
        logs: [...order.logs]
    }));
}

export function findDriverOrder(id: string) {
    return getDriverOrders().find((order) => order.id === id);
}

export function getReturnOrders() {
    return apiReturnOrderCache();
}

export function statusTone(status: string): StatusTone {
    if (/已完成|已收货|已上架|已出库|可售|充足/.test(status)) return 'green';
    if (/配送中|收货中|拣货中|审核中|待仓库确认|待送货/.test(status)) return 'blue';
    if (/异常|无法|失败|冻结/.test(status)) return 'red';
    if (/已关闭|关闭/.test(status)) return 'gray';
    return 'amber';
}

function task(
    id: string,
    role: WarehouseRole,
    title: string,
    type: string,
    sourceNo: string,
    status: TaskStatus,
    tone: StatusTone,
    route: string,
    area: string,
    location: string,
    due: string,
    priority: string,
    primaryAction: string,
    secondaryActions: string[],
    items: TaskItem[],
    meta: Partial<Pick<WarehouseTask, 'warehouse' | 'date' | 'updatedAt' | 'logs' | 'assignedTo'>> = {}
): WarehouseTask {
    const plannedQty = items.reduce((sum, row) => sum + row.planQty, 0);
    const actualQty = items.reduce((sum, row) => sum + row.actualQty, 0);
    return {
        id,
        role,
        title,
        type,
        sourceNo,
        currentNo: id,
        status,
        statusTone: tone,
        warehouse: meta.warehouse || EMPTY,
        area,
        location,
        route,
        due,
        date: meta.date || EMPTY,
        priority,
        skuCount: items.length,
        plannedQty,
        actualQty,
        diffNote: items.length === 0 ? EMPTY : plannedQty === actualQty ? '无差异' : `计划 ${plannedQty}，实际 ${actualQty}，差异 ${Math.max(0, plannedQty - actualQty)}`,
        primaryAction,
        secondaryActions,
        items,
        logs: meta.logs || [],
        updatedAt: meta.updatedAt || EMPTY,
        assignedTo: meta.assignedTo
    };
}

function item(title: string, sku: string, spec: string, batch: string, location: string, barcode: string, planQty: number, actualQty: number, unit: string, temp: string, imageTone: string, stationDemand?: StationDemand[]): TaskItem {
    return {
        id: `${sku}-${batch}`.replace(/[^A-Za-z0-9-]/g, ''),
        title,
        sku,
        spec,
        batch,
        location,
        barcode,
        planQty,
        actualQty,
        unit,
        temp,
        status: actualQty > 0 ? '处理中' : '待处理',
        imageTone,
        stationDemand
    };
}

function inventory(id: string, title: string, sku: string, batch: string, zone: string, location: string, inStock: number, locked: number, available: number, frozen: number, status: string, statusToneValue: StatusTone, imageTone: string): InventoryRow {
    return { id, title, sku, batch, zone, location, inStock, locked, available, frozen, status, statusTone: statusToneValue, imageTone };
}


let cachedApiTasks: WarehouseTask[] = [];
let cachedApiDriverOrders: WarehouseDriverOrder[] = [];
let cachedApiReturnOrders: WarehouseReturnOrder[] = [];

function apiTaskCache(): WarehouseTask[] {
    return cachedApiTasks.map((taskRow) => ({
        ...taskRow,
        items: Array.isArray(taskRow.items) ? taskRow.items.map((row) => ({ ...row, stationDemand: row.stationDemand ? row.stationDemand.map((stationRow) => ({ ...stationRow })) : undefined })) : [],
        logs: Array.isArray(taskRow.logs) ? [...taskRow.logs] : []
    }));
}

function rememberApiTasks(tasks: WarehouseTask[]) {
    cachedApiTasks = tasks.map((taskRow) => ({ ...taskRow, items: taskRow.items.map((itemRow) => ({ ...itemRow })), logs: [...taskRow.logs] }));
}

function apiDriverOrderCache(): WarehouseDriverOrder[] {
    return cachedApiDriverOrders.map((order) => ({
        ...order,
        stations: Array.isArray(order.stations) ? order.stations.map((stationRow) => ({ ...stationRow })) : [],
        logs: Array.isArray(order.logs) ? [...order.logs] : []
    }));
}

function rememberApiDriverOrders(orders: WarehouseDriverOrder[]) {
    cachedApiDriverOrders = orders.map((order) => ({ ...order, stations: order.stations.map((station) => ({ ...station })), logs: [...order.logs] }));
}

function apiReturnOrderCache(): WarehouseReturnOrder[] {
    return cachedApiReturnOrders.map((order) => ({
        ...order,
        items: order.items.map((itemRow) => ({ ...itemRow }))
    }));
}

function rememberApiReturnOrders(orders: WarehouseReturnOrder[]) {
    cachedApiReturnOrders = orders.map((order) => ({
        ...order,
        items: order.items.map((itemRow) => ({ ...itemRow }))
    }));
}
