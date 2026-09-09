<template>
  <section>
    <div class="head">
      <h1 class="page-title">报表中心</h1>
      <span class="sub">固定报表快照与导出任务</span>
    </div>

    <div class="layout">
      <div class="panel cat">
        <div class="phead"><b>固定报表目录</b><span class="cnt">{{ reportTypes.length }} 张</span></div>
        <ul class="rlist">
          <li v-for="item in reportTypes" :key="item.value" :class="{ on: currentType === item.value }" @click="selectType(item.value)">
            <BIcon name="FileBarChart" :size="16" />
            <div class="rmeta"><b>{{ item.label }}</b><span>报表类型 {{ item.value }}</span></div>
          </li>
        </ul>
      </div>

      <div class="panel main">
        <div class="phead"><b>{{ reportName(currentType) }}</b><span class="cnt">共 {{ snapshotTotal }} 条快照</span></div>
        <BFilterBar>
          <el-date-picker v-model="range" type="daterange" range-separator="~" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
          <template #actions>
            <el-button type="primary" @click="loadSnapshots"><BIcon name="Search" :size="15" /> 查询</el-button>
          </template>
        </BFilterBar>

        <el-table v-loading="snapshotLoading" :data="snapshots" style="width: 100%">
          <el-table-column prop="statDate" label="统计日期" width="120" />
          <el-table-column prop="snapshotNo" label="快照编号" width="190" />
          <el-table-column label="数据范围" min-width="180">
            <template #default="{ row }">{{ scopeText(row) }}</template>
          </el-table-column>
          <el-table-column label="指标" min-width="260">
            <template #default="{ row }"><span class="code">{{ row.metricJson }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="90">
            <template #default="{ row }"><BTag :text="row.status === 1 ? '有效' : '失效'" :type="row.status === 1 ? 'ok' : 'danger'" /></template>
          </el-table-column>
        </el-table>
        <el-pagination v-model:current-page="snapshotPage" :page-size="pageSize" :total="snapshotTotal" layout="total, prev, pager, next" @current-change="loadSnapshots" />
      </div>
    </div>

    <div class="panel">
      <div class="phead"><b>导出记录</b><span class="cnt">共 {{ exportTotal }} 条</span></div>
      <el-table v-loading="exportLoading" :data="exportTasks" style="width: 100%">
        <el-table-column prop="exportTaskNo" label="任务编号" width="190" />
        <el-table-column label="报表" width="130"><template #default="{ row }">{{ reportName(row.reportType) }}</template></el-table-column>
        <el-table-column prop="filterJson" label="筛选条件" min-width="200"><template #default="{ row }"><span class="code">{{ row.filterJson || '-' }}</span></template></el-table-column>
        <el-table-column prop="accountId" label="申请账号" width="110" />
        <el-table-column prop="createTime" label="申请时间" width="180" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="exportStatus(row.status).text" :type="exportStatus(row.status).type" /></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="exportPage" :page-size="pageSize" :total="exportTotal" layout="total, prev, pager, next" @current-change="loadExports" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import {
    pageReportExportTasks,
    pageReportSnapshots,
    type ReportExportTaskDTO,
    type ReportSnapshotDTO
} from '@/api/management';

const reportTypes = [
    { value: 1, label: '城市经营报表' },
    { value: 2, label: '供应商报表' },
    { value: 3, label: '自提点报表' },
    { value: 4, label: '仓配作业报表' }
];
const currentType = ref(1);
const range = ref<Date[]>();
const snapshots = ref<ReportSnapshotDTO[]>([]);
const exportTasks = ref<ReportExportTaskDTO[]>([]);
const snapshotLoading = ref(false); const exportLoading = ref(false);
const snapshotPage = ref(1); const exportPage = ref(1); const pageSize = 20;
const snapshotTotal = ref(0); const exportTotal = ref(0);

function reportName(type: number) { return reportTypes.find((item) => item.value === type)?.label || `报表类型 ${type}`; }
function scopeText(row: ReportSnapshotDTO) {
    if (row.cityId) return `城市 ${row.cityId}`;
    if (row.supplierId) return `供应商 ${row.supplierId}`;
    if (row.stationId) return `自提点 ${row.stationId}`;
    if (row.warehouseId) return `仓库 ${row.warehouseId}`;
    return '全局';
}
function exportStatus(status: number) {
    return ({ 10: { text: '生成中', type: 'warn' }, 20: { text: '已完成', type: 'ok' }, 30: { text: '失败', type: 'danger' } } as const)[status as 10 | 20 | 30]
        || { text: String(status), type: 'pri' as const };
}
async function loadSnapshots() {
    snapshotLoading.value = true;
    try {
        const result = await pageReportSnapshots({
            pageNum: snapshotPage.value, pageSize, reportType: currentType.value,
            startDate: range.value?.[0]?.toISOString().slice(0, 10), endDate: range.value?.[1]?.toISOString().slice(0, 10)
        });
        snapshots.value = result.list;
        snapshotTotal.value = result.total;
    } catch {
        snapshots.value = [];
        snapshotTotal.value = 0;
        ElMessage.error('报表快照加载失败');
    } finally { snapshotLoading.value = false; }
}
async function loadExports() {
    exportLoading.value = true;
    try {
        const result = await pageReportExportTasks({ pageNum: exportPage.value, pageSize });
        exportTasks.value = result.list;
        exportTotal.value = result.total;
    } catch {
        exportTasks.value = [];
        exportTotal.value = 0;
        ElMessage.error('导出记录加载失败');
    } finally { exportLoading.value = false; }
}
function selectType(type: number) { currentType.value = type; snapshotPage.value = 1; loadSnapshots(); }
onMounted(() => { loadSnapshots(); loadExports(); });
</script>

<style scoped lang="scss">
.head { display: flex; align-items: baseline; gap: 12px; margin-bottom: 16px; }
.head .sub { font-size: 12px; color: var(--b1-muted); }
.layout { display: grid; grid-template-columns: 280px 1fr; gap: 16px; margin-bottom: 16px; }
.panel { overflow: hidden; margin-bottom: 16px; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.layout .panel { margin-bottom: 0; }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.rlist { list-style: none; margin: 0; padding: 0 8px 12px; }
.cat li { display: flex; align-items: center; gap: 10px; padding: 11px 12px; border-radius: 8px; cursor: pointer; color: var(--b1-muted); }
.cat li:hover { background: var(--b1-panel2); }
.cat li.on { color: var(--b1-pri); background: color-mix(in srgb, var(--b1-pri) 12%, transparent); }
.rmeta { display: flex; flex-direction: column; b { font-size: 13.5px; font-weight: 600; color: var(--b1-text); } span { font-size: 11.5px; color: var(--b1-muted); } }
.code { font-size: 12px; color: var(--b1-muted); font-family: var(--b1-mono, monospace); overflow-wrap: anywhere; }
.el-pagination { justify-content: flex-end; padding: 14px 20px; }
</style>
