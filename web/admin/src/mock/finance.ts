// 财务与风控假数据（分账/分佣/提现/对账/异常资金/风控规则）

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
type Meta = { text: string; type: TagType };

// ===== 分账中心（资金流水，只读）=====
export interface FlowRow {
    flowNo: string;
    bizType: string;
    bizNo: string;
    party: string;
    amount: string;
    direction: 'in' | 'out';
    status: 'success' | 'processing' | 'failed';
    time: string;
}
export const flowStatusMap: Record<string, Meta> = {
    success: { text: '成功', type: 'ok' },
    processing: { text: '处理中', type: 'pri' },
    failed: { text: '失败', type: 'danger' }
};
export const flows: FlowRow[] = [
    { flowNo: 'FL20260709001', bizType: '订单支付', bizNo: 'ORD20260709001', party: '平台', amount: '86.50', direction: 'in', status: 'success', time: '07-09 08:14' },
    { flowNo: 'FL20260709002', bizType: '分账', bizNo: 'ORD20260709006', party: '幸福里自提点', amount: '5.40', direction: 'out', status: 'success', time: '07-09 12:20' },
    { flowNo: 'FL20260709003', bizType: '退款', bizNo: 'AS20260708009', party: '李**', amount: '25.60', direction: 'out', status: 'processing', time: '07-09 10:05' },
    { flowNo: 'FL20260709004', bizType: '提现', bizNo: 'WD20260708003', party: '幸福里自提点', amount: '2,300.00', direction: 'out', status: 'success', time: '07-09 15:30' },
    { flowNo: 'FL20260708005', bizType: '分账', bizNo: 'ORD20260708012', party: '双汇冷鲜', amount: '184.00', direction: 'out', status: 'failed', time: '07-08 22:40' }
];

// ===== 分佣中心 =====
export interface CommissionRow {
    commNo: string;
    orderNo: string;
    product: string;
    target: string;
    targetType: string;
    baseAmount: string;
    fee: string;
    commission: string;
    status: 'pending' | 'settled';
}
export const commStatusMap: Record<string, Meta> = {
    pending: { text: '待分账', type: 'warn' },
    settled: { text: '已入账', type: 'ok' }
};
export const commissions: CommissionRow[] = [
    { commNo: 'CM20260709001', orderNo: 'ORD20260709006', product: '散养土鸡蛋 ×4', target: '幸福里自提点', targetType: '自提点', baseAmount: '75.20', fee: '0.75', commission: '5.26', status: 'settled' },
    { commNo: 'CM20260709002', orderNo: 'ORD20260709006', product: '散养土鸡蛋 ×4', target: '农家优选', targetType: '供应商', baseAmount: '75.20', fee: '0.00', commission: '60.16', status: 'settled' },
    { commNo: 'CM20260709003', orderNo: 'ORD20260709004', product: '有机上海青 ×5', target: '翠湖花园点', targetType: '自提点', baseAmount: '14.00', fee: '0.14', commission: '0.98', status: 'pending' },
    { commNo: 'CM20260709004', orderNo: 'ORD20260709004', product: '有机上海青 ×5', target: '平台', targetType: '平台', baseAmount: '14.00', fee: '0.00', commission: '2.10', status: 'pending' }
];

// ===== 提现审核 =====
export interface WithdrawRow {
    withdrawNo: string;
    applicant: string;
    subjectType: string;
    amount: string;
    available: string;
    deposit: string;
    applyTime: string;
    auditStatus: 'wait' | 'passed' | 'rejected';
    payStatus: 'none' | 'paying' | 'paid' | 'failed';
}
export const wAuditMap: Record<string, Meta> = {
    wait: { text: '待审核', type: 'warn' },
    passed: { text: '已通过', type: 'ok' },
    rejected: { text: '已驳回', type: 'danger' }
};
export const wPayMap: Record<string, Meta> = {
    none: { text: '—', type: 'pri' },
    paying: { text: '转账中', type: 'pri' },
    paid: { text: '已转账', type: 'ok' },
    failed: { text: '转账失败', type: 'danger' }
};
export const withdraws: WithdrawRow[] = [
    { withdrawNo: 'WD20260708003', applicant: '幸福里自提点', subjectType: '自提点', amount: '2,300.00', available: '2,340.50', deposit: '0.00', applyTime: '07-08 16:20', auditStatus: 'wait', payStatus: 'none' },
    { withdrawNo: 'WD20260708001', applicant: '农家优选', subjectType: '供应商', amount: '50,000.00', available: '50,842.50', deposit: '30,000.00', applyTime: '07-08 10:15', auditStatus: 'wait', payStatus: 'none' },
    { withdrawNo: 'WD20260707008', applicant: '阳光社区点', subjectType: '自提点', amount: '1,500.00', available: '1,580.20', deposit: '0.00', applyTime: '07-07 14:40', auditStatus: 'passed', payStatus: 'paid' },
    { withdrawNo: 'WD20260707005', applicant: '鲜果直供', subjectType: '供应商', amount: '20,000.00', available: '18,500.00', deposit: '20,000.00', applyTime: '07-07 09:30', auditStatus: 'rejected', payStatus: 'none' }
];

// ===== 对账中心 =====
export interface ReconRow {
    reconNo: string;
    bizType: string;
    bizNo: string;
    expected: string;
    actual: string;
    diff: string;
    reason: string;
    status: 'pending' | 'handled';
}
export const reconStatusMap: Record<string, Meta> = {
    pending: { text: '待处理', type: 'danger' },
    handled: { text: '已处理', type: 'ok' }
};
export const recons: ReconRow[] = [
    { reconNo: 'RC20260709001', bizType: '支付对账', bizNo: 'ORD20260708012', expected: '204.80', actual: '184.00', diff: '-20.80', reason: '渠道手续费差异', status: 'pending' },
    { reconNo: 'RC20260708002', bizType: '退款对账', bizNo: 'AS20260707021', expected: '11.00', actual: '11.00', diff: '0.00', reason: '一致', status: 'handled' },
    { reconNo: 'RC20260708003', bizType: '分账对账', bizNo: 'ORD20260708012', expected: '184.00', actual: '0.00', diff: '-184.00', reason: '分账失败未入账', status: 'pending' }
];

// ===== 异常资金 =====
export interface RiskFundRow {
    fundNo: string;
    type: string;
    party: string;
    amount: string;
    reason: string;
    foundTime: string;
    status: 'pending' | 'handling' | 'closed';
}
export const riskFundStatusMap: Record<string, Meta> = {
    pending: { text: '待处理', type: 'danger' },
    handling: { text: '处理中', type: 'warn' },
    closed: { text: '已关闭', type: 'ok' }
};
export const riskFunds: RiskFundRow[] = [
    { fundNo: 'RF20260709001', type: '分账失败', party: '双汇冷鲜', amount: '184.00', reason: '收款账户异常', foundTime: '07-08 22:40', status: 'pending' },
    { fundNo: 'RF20260709002', type: '退款失败', party: '李**', amount: '25.60', reason: '原路退回通道超时', foundTime: '07-09 10:05', status: 'handling' },
    { fundNo: 'RF20260708003', type: '提现异常', party: '鲜果直供', amount: '20,000.00', reason: '可提现余额不足', foundTime: '07-07 09:35', status: 'closed' }
];

// ===== 风控规则 =====
export interface RiskRuleRow {
    ruleCode: string;
    name: string;
    scope: string;
    threshold: string;
    action: string;
    enabled: boolean;
}
export const riskRules: RiskRuleRow[] = [
    { ruleCode: 'R-WD-01', name: '单笔提现上限', scope: '提现', threshold: '¥50,000', action: '超限转人工审核', enabled: true },
    { ruleCode: 'R-WD-02', name: '押金不可提现', scope: '提现', threshold: '押金部分', action: '禁止提现（解约释放后可提）', enabled: true },
    { ruleCode: 'R-AS-01', name: '售后频繁标记', scope: '用户', threshold: '30天内 ≥ 5 单', action: '标记恶意退款风险', enabled: true },
    { ruleCode: 'R-ST-01', name: '低评分预警', scope: '自提点', threshold: '评分 < 4.0', action: '进入风控关注', enabled: false }
];
