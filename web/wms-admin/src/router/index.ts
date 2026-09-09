import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import WmsLayout from '@/layouts/WmsLayout.vue';
import LoginView from '@/views/login/LoginView.vue';
import { useSessionStore } from '@/store/session';

const ForbiddenView = () => import('@/views/common/ForbiddenView.vue');
const SupervisorView = () => import('@/views/supervisor/SupervisorView.vue');
const BaseView = () => import('@/views/base/BaseView.vue');
const PurchaseInboundView = () => import('@/views/purchase-inbound/PurchaseInboundView.vue');
const InboundView = () => import('@/views/inbound/InboundView.vue');
const PutawayView = () => import('@/views/putaway/PutawayView.vue');
const InventoryView = () => import('@/views/inventory/InventoryView.vue');
const OutboundView = () => import('@/views/outbound/OutboundView.vue');
const PickingView = () => import('@/views/picking/PickingView.vue');
const LoadingView = () => import('@/views/loading/LoadingView.vue');
const DeliveryView = () => import('@/views/delivery/DeliveryView.vue');
const ReturnView = () => import('@/views/return/ReturnView.vue');
const StockFlowView = () => import('@/views/stock-flow/StockFlowView.vue');
const OperationLogView = () => import('@/views/operation-log/OperationLogView.vue');

export const routes: RouteRecordRaw[] = [
    {
        path: '/login',
        name: 'login',
        component: LoginView,
        meta: { public: true }
    },
    {
        path: '/',
        component: WmsLayout,
        redirect: '/supervisor',
        children: [
            { path: 'supervisor', name: 'supervisor', component: SupervisorView, meta: { title: '主管工作台', permission: 'wms:inbound:view' } },
            { path: 'base', name: 'base', component: BaseView, meta: { title: '基础数据', permission: 'wms:warehouse:view' } },
            { path: 'purchase-inbound', name: 'purchaseInbound', component: PurchaseInboundView, meta: { title: '采购到仓', permission: 'purchase:order:view' } },
            { path: 'inbound', name: 'inbound', component: InboundView, meta: { title: '收货入库', permission: 'wms:inbound:view' } },
            { path: 'putaway', name: 'putaway', component: PutawayView, meta: { title: '上架作业', permission: 'wms:putaway:view' } },
            { path: 'inventory', name: 'inventory', component: InventoryView, meta: { title: '库存管理', permission: 'wms:inventory:view' } },
            { path: 'outbound', name: 'outbound', component: OutboundView, meta: { title: '出库单据', permission: 'wms:outbound:view' } },
            { path: 'picking', name: 'picking', component: PickingView, meta: { title: '拣货复检', permission: 'wms:pick:view' } },
            { path: 'loading', name: 'loading', component: LoadingView, meta: { title: '装车出库', permission: 'wms:loading:view' } },
            { path: 'delivery', name: 'delivery', component: DeliveryView, meta: { title: '配送线路', permission: 'wms:delivery:view' } },
            { path: 'return', name: 'return', component: ReturnView, meta: { title: '回仓处理', permission: 'wms:return:view' } },
            { path: 'stock-flow', name: 'stockFlow', component: StockFlowView, meta: { title: '库存流水', permission: 'wms:inventory-log:view' } },
            { path: 'operation-log', name: 'operationLog', component: OperationLogView, meta: { title: '操作日志', permission: 'wms:operation-log:view' } },

            { path: '403', name: 'forbidden', component: ForbiddenView, meta: { title: '无权访问' } }
        ]
    }
];

export const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes
});

router.beforeEach((to) => {
    if (to.meta.public) {
        return true;
    }
    const session = useSessionStore();
    if (!session.token) {
        return '/login';
    }
    // 未授权路由拦截：需要权限码且当前岗位不具备 → 跳 403
    const need = to.meta.permission as string | undefined;
    if (need && !session.hasPerm(need)) return '/403';
    return true;
});
