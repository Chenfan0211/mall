import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import WmsLayout from '@/layouts/WmsLayout.vue';
import LoginView from '@/views/login/LoginView.vue';
import { useSessionStore } from '@/store/session';

const ForbiddenView = () => import('@/views/common/ForbiddenView.vue');
import SupervisorView from '@/views/supervisor/SupervisorView.vue';
import BaseView from '@/views/base/BaseView.vue';
import PurchaseInboundView from '@/views/purchase-inbound/PurchaseInboundView.vue';
import InboundView from '@/views/inbound/InboundView.vue';
import PutawayView from '@/views/putaway/PutawayView.vue';
import InventoryView from '@/views/inventory/InventoryView.vue';
import OutboundView from '@/views/outbound/OutboundView.vue';
import PickingView from '@/views/picking/PickingView.vue';
import LoadingView from '@/views/loading/LoadingView.vue';
import DeliveryView from '@/views/delivery/DeliveryView.vue';
import ReturnView from '@/views/return/ReturnView.vue';
import StockFlowView from '@/views/stock-flow/StockFlowView.vue';
import OperationLogView from '@/views/operation-log/OperationLogView.vue';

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
            { path: 'supervisor', name: 'supervisor', component: SupervisorView, meta: { title: '主管工作台', permission: 'wms:supervisor' } },
            { path: 'base', name: 'base', component: BaseView, meta: { title: '基础数据', permission: 'wms:base' } },
            { path: 'purchase-inbound', name: 'purchaseInbound', component: PurchaseInboundView, meta: { title: '采购到仓', permission: 'wms:purchase' } },
            { path: 'inbound', name: 'inbound', component: InboundView, meta: { title: '收货入库', permission: 'wms:inbound' } },
            { path: 'putaway', name: 'putaway', component: PutawayView, meta: { title: '上架作业', permission: 'wms:putaway' } },
            { path: 'inventory', name: 'inventory', component: InventoryView, meta: { title: '库存管理', permission: 'wms:inventory' } },
            { path: 'outbound', name: 'outbound', component: OutboundView, meta: { title: '出库单据', permission: 'wms:outbound' } },
            { path: 'picking', name: 'picking', component: PickingView, meta: { title: '拣货复检', permission: 'wms:picking' } },
            { path: 'loading', name: 'loading', component: LoadingView, meta: { title: '装车出库', permission: 'wms:loading' } },
            { path: 'delivery', name: 'delivery', component: DeliveryView, meta: { title: '配送线路', permission: 'wms:delivery' } },
            { path: 'return', name: 'return', component: ReturnView, meta: { title: '回仓处理', permission: 'wms:return' } },
            { path: 'stock-flow', name: 'stockFlow', component: StockFlowView, meta: { title: '库存流水', permission: 'wms:stock-flow' } },
            { path: 'operation-log', name: 'operationLog', component: OperationLogView, meta: { title: '操作日志', permission: 'wms:log' } },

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
    // 刷新后 permissions 未加载则按持久化 roleCode 重新加载（假数据模式取本地映射）
    if (!session.permissions.length) session.loadPermissions();
    // 未授权路由拦截：需要权限码且当前岗位不具备 → 跳 403
    const need = to.meta.permission as string | undefined;
    if (need && !session.hasPerm(need)) return '/403';
    return true;
});
