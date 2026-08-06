// 报表中心 mock 数据：固定报表清单 + 示例明细。
type TagType = 'pri' | 'ok' | 'warn' | 'danger';

export interface StatusMeta { text: string; type: TagType }

// 固定报表目录（第一版仅固定报表，无自定义 BI）
export interface ReportDef {
    code: string;
    name: string;
    group: string;
    desc: string;
    dims: string[];       // 支持的维度筛选
    updateFreq: string;   // 更新频率
}

export const reportDefs: ReportDef[] = [
    { code: 'RPT_GMV', name: 'GMV 日报', group: '经营', desc: '按城市/团期维度的成交额、订单量、客单价', dims: ['日期', '城市', '团期'], updateFreq: '每日 06:00' },
    { code: 'RPT_ORDER', name: '订单履约报表', group: '经营', desc: '下单量、支付率、履约率、取消率', dims: ['日期', '城市'], updateFreq: '每日 06:00' },
    { code: 'RPT_AFTERSALE', name: '售后分析报表', group: '经营', desc: '售后率、退款金额、责任方分布', dims: ['日期', '城市', '责任方'], updateFreq: '每日 07:00' },
    { code: 'RPT_LEADER', name: '团长业绩报表', group: '团长', desc: '团长成交、佣金、评分、履约异常', dims: ['月份', '城市', '团长'], updateFreq: '每日 07:00' },
    { code: 'RPT_SUPPLIER', name: '供应商供货报表', group: '供应链', desc: '供货量、差异率、结算金额、扣项', dims: ['月份', '供应商'], updateFreq: '每日 07:30' },
    { code: 'RPT_WMS', name: '仓配作业报表', group: '仓配', desc: '入库量、拣货时效、出库准点率、缺货率', dims: ['日期', '仓库'], updateFreq: '每日 06:30' },
    { code: 'RPT_FINANCE', name: '财务对账报表', group: '财务', desc: '分账金额、提现金额、押金、对账差异', dims: ['月份', '城市'], updateFreq: '每日 08:00' },
    { code: 'RPT_WITHDRAW', name: '提现明细报表', group: '财务', desc: '提现申请、审核、打款状态与流水', dims: ['月份', '对象类型'], updateFreq: '实时' }
];

// 报表预览示例明细（GMV 日报）
export interface ReportRow {
    date: string;
    city: string;
    gmv: number;
    orders: number;
    avgPrice: number;
    fulfillRate: number;
}

export const reportSample: ReportRow[] = [
    { date: '2026-08-04', city: '杭州', gmv: 486200, orders: 3820, avgPrice: 127.3, fulfillRate: 98.6 },
    { date: '2026-08-04', city: '宁波', gmv: 312400, orders: 2610, avgPrice: 119.7, fulfillRate: 97.9 },
    { date: '2026-08-04', city: '温州', gmv: 208900, orders: 1840, avgPrice: 113.5, fulfillRate: 96.4 },
    { date: '2026-08-04', city: '绍兴', gmv: 154300, orders: 1360, avgPrice: 113.5, fulfillRate: 98.1 },
    { date: '2026-08-04', city: '嘉兴', gmv: 121800, orders: 1090, avgPrice: 111.7, fulfillRate: 95.8 }
];

// 导出任务记录
export interface ExportTask {
    taskNo: string;
    reportName: string;
    range: string;
    applicant: string;
    createTime: string;
    status: string;
}

export const exportStatusMap: Record<string, StatusMeta> = {
    doing: { text: '生成中', type: 'warn' },
    done: { text: '已完成', type: 'ok' },
    failed: { text: '失败', type: 'danger' }
};

export const exportTasks: ExportTask[] = [
    { taskNo: 'EXP20260804001', reportName: 'GMV 日报', range: '2026-07-01 ~ 2026-07-31', applicant: '张运营', createTime: '08-04 09:12', status: 'done' },
    { taskNo: 'EXP20260804002', reportName: '售后分析报表', range: '2026-07-01 ~ 2026-07-31', applicant: '李风控', createTime: '08-04 09:40', status: 'doing' },
    { taskNo: 'EXP20260803011', reportName: '供应商供货报表', range: '2026-07 月', applicant: '王采购', createTime: '08-03 17:22', status: 'done' },
    { taskNo: 'EXP20260803008', reportName: '财务对账报表', range: '2026-07 月', applicant: '赵财务', createTime: '08-03 15:06', status: 'failed' }
];
