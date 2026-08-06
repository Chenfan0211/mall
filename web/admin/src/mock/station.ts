// 自提点与团长假数据

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
type Meta = { text: string; type: TagType };

// ===== 自提点 =====
export interface StationRow {
    stationNo: string;
    name: string;
    leader: string;
    city: string;
    address: string;
    members: number;
    fulfillRate: number;
    score: number;
    commission: string;
    status: 'on' | 'rest' | 'off';
    lowScoreCount: number;
    exceptionCount: number;
}
export const stationStatusMap: Record<string, Meta> = {
    on: { text: '营业中', type: 'ok' },
    rest: { text: '休假中', type: 'warn' },
    off: { text: '已停用', type: 'danger' }
};
export const stations: StationRow[] = [
    { stationNo: 'ST001', name: '幸福里自提点', leader: '王芳', city: '杭州', address: '西湖区文一路 88 号', members: 320, fulfillRate: 98, score: 4.9, commission: '2,340.50', status: 'on', lowScoreCount: 1, exceptionCount: 0 },
    { stationNo: 'ST002', name: '阳光社区点', leader: '李强', city: '杭州', address: '拱墅区莫干山路 120 号', members: 210, fulfillRate: 92, score: 4.3, commission: '1,580.20', status: 'on', lowScoreCount: 5, exceptionCount: 2 },
    { stationNo: 'ST003', name: '翠湖花园点', leader: '张敏', city: '宁波', address: '海曙区中山西路 55 号', members: 156, fulfillRate: 95, score: 4.6, commission: '980.00', status: 'rest', lowScoreCount: 2, exceptionCount: 1 },
    { stationNo: 'ST004', name: '和美家园点', leader: '陈云', city: '苏州', address: '工业园区星海街 200 号', members: 88, fulfillRate: 85, score: 3.8, commission: '420.60', status: 'off', lowScoreCount: 8, exceptionCount: 4 }
];

// ===== 团长审核 =====
export interface LeaderAuditRow {
    applyNo: string;
    name: string;
    mobile: string;
    city: string;
    address: string;
    members: number;
    applyTime: string;
    status: 'pending' | 'passed' | 'rejected' | 'need_info';
}
export const leaderAuditStatusMap: Record<string, Meta> = {
    pending: { text: '待审核', type: 'warn' },
    passed: { text: '已通过', type: 'ok' },
    rejected: { text: '已驳回', type: 'danger' },
    need_info: { text: '待补资料', type: 'pri' }
};
export const leaderAudits: LeaderAuditRow[] = [
    { applyNo: 'LA20260708009', name: '刘洋', mobile: '138****5521', city: '苏州', address: '姑苏区人民路 66 号', members: 45, applyTime: '07-08 14:20', status: 'pending' },
    { applyNo: 'LA20260708006', name: '周婷', mobile: '139****3390', city: '杭州', address: '滨江区江南大道 300 号', members: 120, applyTime: '07-08 10:05', status: 'pending' },
    { applyNo: 'LA20260707012', name: '吴磊', mobile: '137****8845', city: '宁波', address: '江北区大庆北路 12 号', members: 30, applyTime: '07-07 16:40', status: 'need_info' },
    { applyNo: 'LA20260706003', name: '郑丽', mobile: '135****2201', city: '杭州', address: '余杭区文一西路 999 号', members: 210, applyTime: '07-06 09:15', status: 'passed' }
];

// ===== 休假管理 =====
export interface LeaveRow {
    leaveNo: string;
    station: string;
    period: string;
    dateRange: string;
    reason: string;
    affectedOrders: number;
    status: 'pending' | 'approved' | 'rejected';
}
export const leaveStatusMap: Record<string, Meta> = {
    pending: { text: '待审批', type: 'warn' },
    approved: { text: '已批准', type: 'ok' },
    rejected: { text: '已驳回', type: 'danger' }
};
export const leaves: LeaveRow[] = [
    { leaveNo: 'LV20260709001', station: '翠湖花园点', period: '7月10-12日', dateRange: '07-10 ~ 07-12', reason: '店主外出', affectedOrders: 8, status: 'pending' },
    { leaveNo: 'LV20260708002', station: '阳光社区点', period: '7月9日', dateRange: '07-09', reason: '设备检修', affectedOrders: 3, status: 'approved' },
    { leaveNo: 'LV20260707005', station: '和美家园点', period: '7月7-8日', dateRange: '07-07 ~ 07-08', reason: '个人原因', affectedOrders: 0, status: 'rejected' }
];

// ===== 签收到店追踪 =====
export interface SignRow {
    signNo: string;
    station: string;
    driver: string;
    signTime: string;
    orderCount: number;
    hasException: boolean;
    exceptionNote: string;
}
export const signs: SignRow[] = [
    { signNo: 'SG20260709001', station: '幸福里自提点', driver: '司机-赵师傅', signTime: '07-09 09:32', orderCount: 42, hasException: false, exceptionNote: '' },
    { signNo: 'SG20260709002', station: '阳光社区点', driver: '司机-钱师傅', signTime: '07-09 09:48', orderCount: 28, hasException: true, exceptionNote: '2 单商品破损' },
    { signNo: 'SG20260709003', station: '翠湖花园点', driver: '司机-孙师傅', signTime: '07-09 10:15', orderCount: 15, hasException: true, exceptionNote: '1 单缺货' },
    { signNo: 'SG20260709004', station: '和美家园点', driver: '司机-赵师傅', signTime: '07-09 10:40', orderCount: 9, hasException: false, exceptionNote: '' }
];

// ===== 团长评分 =====
export interface ScoreRow {
    station: string;
    leader: string;
    total: number;
    signRate: number;
    shortageRate: number;
    reviewScore: number;
    leaveFreq: number;
    exceptionCount: number;
    trend: 'up' | 'down' | 'flat';
}
export const scores: ScoreRow[] = [
    { station: '幸福里自提点', leader: '王芳', total: 4.9, signRate: 99, shortageRate: 0.5, reviewScore: 4.9, leaveFreq: 0, exceptionCount: 0, trend: 'up' },
    { station: '翠湖花园点', leader: '张敏', total: 4.6, signRate: 96, shortageRate: 1.2, reviewScore: 4.5, leaveFreq: 1, exceptionCount: 1, trend: 'flat' },
    { station: '阳光社区点', leader: '李强', total: 4.3, signRate: 92, shortageRate: 2.8, reviewScore: 4.1, leaveFreq: 2, exceptionCount: 2, trend: 'down' },
    { station: '和美家园点', leader: '陈云', total: 3.8, signRate: 85, shortageRate: 4.5, reviewScore: 3.6, leaveFreq: 3, exceptionCount: 4, trend: 'down' }
];
