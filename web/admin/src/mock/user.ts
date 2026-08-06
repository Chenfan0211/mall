// 用户与营销假数据（用户/评论/活动/消息）· 不含积分、优惠券

type TagType = 'pri' | 'ok' | 'warn' | 'danger';
type Meta = { text: string; type: TagType };

// ===== 用户中心 =====
export interface UserRow {
    userNo: string;
    nickname: string;
    mobile: string;
    source: string;
    orderCount: number;
    afsCount: number;
    lastOrder: string;
    risk: '' | 'refund' | 'lowscore' | 'frequent';
    status: 'active' | 'frozen';
}
export const userRiskMap: Record<string, Meta> = {
    '': { text: '正常', type: 'ok' },
    refund: { text: '恶意退款', type: 'danger' },
    lowscore: { text: '低评倾向', type: 'warn' },
    frequent: { text: '售后频繁', type: 'warn' }
};
export const userStatusMap: Record<string, Meta> = {
    active: { text: '正常', type: 'ok' },
    frozen: { text: '已冻结', type: 'danger' }
};
export const users: UserRow[] = [
    { userNo: 'U100231', nickname: '王小芳', mobile: '138****2011', source: '公众号', orderCount: 42, afsCount: 1, lastOrder: '07-08', risk: '', status: 'active' },
    { userNo: 'U100198', nickname: '李大强', mobile: '139****8830', source: '小程序', orderCount: 18, afsCount: 6, lastOrder: '07-08', risk: 'frequent', status: 'active' },
    { userNo: 'U100156', nickname: '张敏敏', mobile: '137****1265', source: '公众号', orderCount: 8, afsCount: 4, lastOrder: '07-07', risk: 'refund', status: 'frozen' },
    { userNo: 'U100088', nickname: '陈晨', mobile: '135****7788', source: '小程序', orderCount: 30, afsCount: 2, lastOrder: '07-09', risk: 'lowscore', status: 'active' }
];

// ===== 评论中心 =====
export interface CommentRow {
    commentNo: string;
    user: string;
    mobile: string;
    product: string;
    score: number;
    content: string;
    time: string;
    status: 'show' | 'pending' | 'hidden' | 'deleted';
}
export const commentStatusMap: Record<string, Meta> = {
    show: { text: '展示中', type: 'ok' },
    pending: { text: '低评待处理', type: 'warn' },
    hidden: { text: '已隐藏', type: 'pri' },
    deleted: { text: '已删除', type: 'danger' }
};
export const comments: CommentRow[] = [
    { commentNo: 'CMT20260709001', user: '王小芳', mobile: '138****2011', product: '散养土鸡蛋', score: 5, content: '鸡蛋很新鲜，包装也好，下次还买！', time: '07-09 12:30', status: 'show' },
    { commentNo: 'CMT20260709002', user: '李大强', mobile: '139****8830', product: '冷鲜猪后腿肉', score: 2, content: '肉不太新鲜，有点异味，失望。', time: '07-09 13:10', status: 'pending' },
    { commentNo: 'CMT20260708003', user: '陈晨', mobile: '135****7788', product: '有机上海青', score: 1, content: '缺斤少两，送到时都蔫了。', time: '07-08 18:45', status: 'pending' },
    { commentNo: 'CMT20260708004', user: '张敏敏', mobile: '137****1265', product: '烟台红富士苹果', score: 3, content: '一般般，不甜。', time: '07-08 09:20', status: 'hidden' }
];

// ===== 活动运营（运营位）=====
export interface ActivityRow {
    actNo: string;
    name: string;
    position: string;
    type: string;
    validRange: string;
    productCount: number;
    status: 'draft' | 'online' | 'offline';
}
export const activityStatusMap: Record<string, Meta> = {
    draft: { text: '未发布', type: 'pri' },
    online: { text: '展示中', type: 'ok' },
    offline: { text: '已停用', type: 'danger' }
};
export const activities: ActivityRow[] = [
    { actNo: 'ACT2026070901', name: '夏日水果季', position: '首页 Banner', type: 'Banner', validRange: '07-09 ~ 07-20', productCount: 12, status: 'online' },
    { actNo: 'ACT2026070902', name: '每日鲜蔬专区', position: '金刚区', type: '活动入口', validRange: '长期', productCount: 24, status: 'online' },
    { actNo: 'ACT2026071001', name: '肉禽满减周', position: '首页 Banner', type: 'Banner', validRange: '07-10 ~ 07-16', productCount: 8, status: 'draft' },
    { actNo: 'ACT2026070801', name: '端午礼盒', position: '活动页', type: '专题页', validRange: '已结束', productCount: 6, status: 'offline' }
];

// ===== 消息触达 =====
export interface MessageRow {
    msgNo: string;
    title: string;
    channel: string;
    target: string;
    sendTime: string;
    reach: number;
    status: 'draft' | 'sent' | 'sending';
}
export const messageStatusMap: Record<string, Meta> = {
    draft: { text: '草稿', type: 'pri' },
    sending: { text: '发送中', type: 'warn' },
    sent: { text: '已发送', type: 'ok' }
};
export const messages: MessageRow[] = [
    { msgNo: 'MSG20260709001', title: '7月9日晚市团开团提醒', channel: '站内信', target: '杭州活跃用户', sendTime: '07-09 18:00', reach: 3280, status: 'sent' },
    { msgNo: 'MSG20260709002', title: '您有一笔退款已到账', channel: '公众号模板', target: '退款用户', sendTime: '07-09 15:30', reach: 42, status: 'sent' },
    { msgNo: 'MSG20260710001', title: '肉禽满减周预告', channel: '站内信', target: '全部用户', sendTime: '07-10 09:00', reach: 0, status: 'draft' }
];
