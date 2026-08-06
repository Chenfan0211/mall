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
            { path: 'dashboard', component: DashboardView, meta: { title: '运营驾驶舱', permission: 'operation:dashboard' } },
            { path: 'operation/todo', component: TodoCenterView, meta: { title: '待办中心', permission: 'operation:todo' } },
            { path: 'operation/exception', component: ExceptionCenterView, meta: { title: '异常中心', permission: 'operation:exception' } },
            { path: 'operation/city-rank', component: CityRankView, meta: { title: '城市排行', permission: 'operation:city-rank' } },

            { path: 'product-sale', component: ProductSaleView, meta: { title: '商品中心', permission: 'product:product' } },
            { path: 'product/group-period', component: PeriodManageView, meta: { title: '团期管理', permission: 'sale:period' } },

            { path: 'fulfillment', component: OrderCenterView, meta: { title: '订单中心', permission: 'trade:order' } },
            { path: 'fulfillment/track', component: FulfillTrackView, meta: { title: '履约跟踪', permission: 'trade:fulfillment' } },
            { path: 'fulfillment/after-sale', component: AfterSaleView, meta: { title: '售后中心', permission: 'aftersale:after-sale' } },
            { path: 'fulfillment/shortage', component: ShortageView, meta: { title: '缺货处理', permission: 'trade:stockout' } },

            { path: 'station-leader', component: StationLeaderView, meta: { title: '自提点管理', permission: 'station:list' } },
            { path: 'station/leader-audit', component: LeaderAuditView, meta: { title: '团长审核', permission: 'station:audit' } },
            { path: 'station/leave', component: StationLeaveView, meta: { title: '休假管理', permission: 'station:leave' } },
            { path: 'station/sign-track', component: SignTrackView, meta: { title: '签收到店追踪', permission: 'station:sign' } },
            { path: 'station/leader-score', component: LeaderScoreView, meta: { title: '团长评分', permission: 'station:score' } },

            { path: 'supplier-purchase', component: SupplierPurchaseView, meta: { title: '供应商管理', permission: 'supplier:profile' } },
            { path: 'supplier/purchase-order', component: PurchaseCoordView, meta: { title: '采购协同', permission: 'purchase:order' } },
            { path: 'supplier/delivery', component: DeliveryTrackView, meta: { title: '送货单追踪', permission: 'delivery:order' } },
            { path: 'supplier/after-sale', component: SupplierAfterSaleView, meta: { title: '供应商售后', permission: 'supplier:aftersale' } },
            { path: 'supplier/settlement', component: SupplierSettleView, meta: { title: '供应商结算', permission: 'finance:supplier-settlement' } },

            { path: 'finance-risk', component: FinanceRiskView, meta: { title: '分账中心', permission: 'finance:split' } },
            { path: 'finance/commission', component: CommissionView, meta: { title: '分佣中心', permission: 'finance:commission' } },
            { path: 'finance/withdraw', component: WithdrawAuditView, meta: { title: '提现审核', permission: 'finance:withdraw' } },
            { path: 'finance/reconciliation', component: ReconciliationView, meta: { title: '对账中心', permission: 'finance:reconciliation' } },
            { path: 'finance/risk-fund', component: RiskFundView, meta: { title: '异常资金', permission: 'finance:risk-fund' } },
            { path: 'finance/risk-rules', component: RiskRulesView, meta: { title: '风控规则', permission: 'finance:risk-rules' } },

            { path: 'user-marketing', component: UserMarketingView, meta: { title: '用户中心', permission: 'user:list' } },
            { path: 'marketing/comment', component: CommentView, meta: { title: '评论中心', permission: 'user:comment' } },
            { path: 'marketing/activity', component: ActivityView, meta: { title: '活动运营', permission: 'content:activity' } },
            { path: 'marketing/message', component: MessageView, meta: { title: '消息触达', permission: 'notify:message' } },

            { path: 'report-system', component: ReportSystemView, meta: { title: '报表中心', permission: 'report:list' } },
            { path: 'system/permission', component: SystemPermissionView, meta: { title: '权限与账号', permission: 'system:account' } },
            { path: 'system/config', component: SystemConfigView, meta: { title: '基础配置', permission: 'system:dict' } },
            { path: 'system/job', component: SystemJobView, meta: { title: '系统任务', permission: 'system:job' } },
            { path: 'system/log', component: OperationLogView, meta: { title: '操作日志', permission: 'system:log' } },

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
    // 刷新后 permissions 未加载则按持久化的 roleCode 重新加载（假数据模式取本地映射）
    if (!session.permissions.length) session.loadPermissions();
    // 未授权路由拦截：需要权限码且当前角色不具备 → 跳 403
    const need = to.meta.permission as string | undefined;
    if (need && !session.hasPerm(need)) return '/403';
    return true;
});
