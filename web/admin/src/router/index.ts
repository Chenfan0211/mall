import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';
import AdminLayout from '@/layouts/AdminLayout.vue';
import LoginView from '@/views/login/LoginView.vue';
import { useSessionStore } from '@/store/session';

const ForbiddenView = () => import('@/views/common/ForbiddenView.vue');

// 现有 8 个页面沿用（后续阶段逐步拆分为独立页）
const DashboardView = () => import('@/views/dashboard/DashboardView.vue');
const TodoCenterView = () => import('@/views/operation/TodoCenterView.vue');
const ExceptionCenterView = () => import('@/views/operation/ExceptionCenterView.vue');
const CityRankView = () => import('@/views/operation/CityRankView.vue');
const ProductSaleView = () => import('@/views/product-sale/ProductSaleView.vue');
const PeriodManageView = () => import('@/views/product-sale/PeriodManageView.vue');
const OrderCenterView = () => import('@/views/fulfillment/OrderCenterView.vue');
const AfterSaleView = () => import('@/views/fulfillment/AfterSaleView.vue');
const FulfillTrackView = () => import('@/views/fulfillment/FulfillTrackView.vue');
const ShortageView = () => import('@/views/fulfillment/ShortageView.vue');
const StationLeaderView = () => import('@/views/station-leader/StationLeaderView.vue');
const LeaderAuditView = () => import('@/views/station-leader/LeaderAuditView.vue');
const StationLeaveView = () => import('@/views/station-leader/StationLeaveView.vue');
const SignTrackView = () => import('@/views/station-leader/SignTrackView.vue');
const LeaderScoreView = () => import('@/views/station-leader/LeaderScoreView.vue');
const SupplierPurchaseView = () => import('@/views/supplier-purchase/SupplierPurchaseView.vue');
const PurchaseCoordView = () => import('@/views/supplier-purchase/PurchaseCoordView.vue');
const DeliveryTrackView = () => import('@/views/supplier-purchase/DeliveryTrackView.vue');
const SupplierAfterSaleView = () => import('@/views/supplier-purchase/SupplierAfterSaleView.vue');
const SupplierSettleView = () => import('@/views/supplier-purchase/SupplierSettleView.vue');
const FinanceRiskView = () => import('@/views/finance-risk/FinanceRiskView.vue');
const CommissionView = () => import('@/views/finance/CommissionView.vue');
const WithdrawAuditView = () => import('@/views/finance/WithdrawAuditView.vue');
const ReconciliationView = () => import('@/views/finance/ReconciliationView.vue');
const RiskFundView = () => import('@/views/finance/RiskFundView.vue');
const RiskRulesView = () => import('@/views/finance/RiskRulesView.vue');
const UserMarketingView = () => import('@/views/user-marketing/UserMarketingView.vue');
const CommentView = () => import('@/views/marketing/CommentView.vue');
const ActivityView = () => import('@/views/marketing/ActivityView.vue');
const MessageView = () => import('@/views/marketing/MessageView.vue');
const ReportSystemView = () => import('@/views/report-system/ReportSystemView.vue');
const SystemPermissionView = () => import('@/views/system/SystemPermissionView.vue');
const SystemConfigView = () => import('@/views/system/SystemConfigView.vue');
const SystemJobView = () => import('@/views/system/SystemJobView.vue');
const OperationLogView = () => import('@/views/system/OperationLogView.vue');

export const routes: RouteRecordRaw[] = [
    { path: '/login', name: 'login', component: LoginView, meta: { public: true } },
    {
        path: '/',
        component: AdminLayout,
        redirect: '/dashboard',
        children: [
            { path: 'dashboard', component: DashboardView, meta: { title: '运营驾驶舱', permission: 'operation:dashboard:view' } },
            { path: 'operation/todo', component: TodoCenterView, meta: { title: '待办中心', permission: 'operation:todo:view' } },
            { path: 'operation/exception', component: ExceptionCenterView, meta: { title: '异常中心', permission: 'operation:exception:view' } },
            { path: 'operation/city-rank', component: CityRankView, meta: { title: '城市排行', permission: 'report:snapshot:view' } },

            { path: 'product-sale', component: ProductSaleView, meta: { title: '商品中心', permission: 'product:product:view' } },
            { path: 'product/group-period', component: PeriodManageView, meta: { title: '团期管理', permission: 'sale:period:view' } },

            { path: 'fulfillment', component: OrderCenterView, meta: { title: '订单中心', permission: 'trade:order:view' } },
            { path: 'fulfillment/track', component: FulfillTrackView, meta: { title: '履约跟踪', permission: 'trade:fulfillment:view' } },
            { path: 'fulfillment/after-sale', component: AfterSaleView, meta: { title: '售后中心', permission: 'aftersale:after-sale:view' } },
            { path: 'fulfillment/shortage', component: ShortageView, meta: { title: '缺货处理', permission: 'trade:stockout:view' } },

            { path: 'station-leader', component: StationLeaderView, meta: { title: '自提点管理', permission: 'station:leader-audit:view' } },
            { path: 'station/leader-audit', component: LeaderAuditView, meta: { title: '团长审核', permission: 'station:leader-audit:view' } },
            { path: 'station/leave', component: StationLeaveView, meta: { title: '休假管理', permission: 'station:leader-audit:view' } },
            { path: 'station/sign-track', component: SignTrackView, meta: { title: '签收到店追踪', permission: 'wms:driver-sign:view' } },
            { path: 'station/leader-score', component: LeaderScoreView, meta: { title: '团长评分', permission: 'station:leader-score:view' } },

            { path: 'supplier-purchase', component: SupplierPurchaseView, meta: { title: '供应商管理', permission: 'supplier:profile:view' } },
            { path: 'supplier/purchase-order', component: PurchaseCoordView, meta: { title: '采购协同', permission: 'purchase:order:view' } },
            { path: 'supplier/delivery', component: DeliveryTrackView, meta: { title: '送货单追踪', permission: 'delivery:order:view' } },
            { path: 'supplier/after-sale', component: SupplierAfterSaleView, meta: { title: '供应商售后', permission: 'aftersale:after-sale:view' } },
            { path: 'supplier/settlement', component: SupplierSettleView, meta: { title: '供应商结算', permission: 'finance:supplier-settlement:view' } },

            { path: 'finance-risk', component: FinanceRiskView, meta: { title: '分账中心', permission: 'finance:split:view' } },
            { path: 'finance/commission', component: CommissionView, meta: { title: '分佣中心', permission: 'finance:commission:view' } },
            { path: 'finance/withdraw', component: WithdrawAuditView, meta: { title: '提现审核', permission: 'finance:withdraw:view' } },
            { path: 'finance/reconciliation', component: ReconciliationView, meta: { title: '对账中心', permission: 'finance:reconciliation:view' } },
            { path: 'finance/risk-fund', component: RiskFundView, meta: { title: '异常资金', permission: 'operation:exception:view' } },
            { path: 'finance/risk-rules', component: RiskRulesView, meta: { title: '风控规则', permission: 'system:config:view' } },

            { path: 'user-marketing', component: UserMarketingView, meta: { title: '用户中心', permission: 'user:user:view' } },
            { path: 'marketing/comment', component: CommentView, meta: { title: '评论中心', permission: 'user:user:view' } },
            { path: 'marketing/activity', component: ActivityView, meta: { title: '活动运营', permission: 'content:activity:view' } },
            { path: 'marketing/message', component: MessageView, meta: { title: '消息触达', permission: 'notify:message:view' } },

            { path: 'report-system', component: ReportSystemView, meta: { title: '报表中心', permission: 'report:snapshot:view' } },
            { path: 'system/permission', component: SystemPermissionView, meta: { title: '权限与账号', permission: 'system:account:view' } },
            { path: 'system/config', component: SystemConfigView, meta: { title: '基础配置', permission: 'system:dict:view' } },
            { path: 'system/job', component: SystemJobView, meta: { title: '系统任务', permission: 'system:task:view' } },
            { path: 'system/log', component: OperationLogView, meta: { title: '操作日志', permission: 'system:log:view' } },

            { path: '403', component: ForbiddenView, meta: { title: '无权访问' } }
        ]
    }
];

export const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes
});

router.beforeEach((to) => {
    if (to.meta.public) return true;
    const session = useSessionStore();
    if (!session.token) return '/login';
    // 未授权路由拦截：需要权限码且当前角色不具备 → 跳 403
    const need = to.meta.permission as string | undefined;
    if (need && !session.hasPerm(need)) return '/403';
    return true;
});
