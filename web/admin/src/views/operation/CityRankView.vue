<template>
  <section>
    <div class="head">
      <h1 class="page-title">城市排行</h1>
      <div class="act">
        <el-date-picker v-model="range" type="daterange" range-separator="至" start-placeholder="开始" end-placeholder="结束" style="width: 260px" />
      </div>
    </div>
    <div class="panel">
      <div class="phead"><b><BIcon name="Trophy" :size="18" /> 城市表现排名</b><span class="cnt">来自报表快照</span></div>
      <el-table v-loading="loading" :data="cityRank" style="width: 100%">
        <el-table-column label="快照编号" width="190">
          <template #default="{ row }">
            <span class="code">{{ row.snapshotNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="cityId" label="城市ID" width="120"><template #default="{ row }">{{ row.cityId || '-' }}</template></el-table-column>
        <el-table-column label="GMV" width="130"><template #default="{ row }">{{ metricValue(row.metricJson, 'pay_amount') }}</template></el-table-column>
        <el-table-column label="订单数" width="110"><template #default="{ row }">{{ metricValue(row.metricJson, 'order_count') }}</template></el-table-column>
        <el-table-column label="退款率" width="100"><template #default="{ row }">{{ metricValue(row.metricJson, 'refund_rate') }}</template></el-table-column>
        <el-table-column label="缺货率" width="100"><template #default="{ row }">{{ metricValue(row.metricJson, 'shortage_rate') }}</template></el-table-column>
        <el-table-column label="履约率" min-width="200">
          <template #default="{ row }">
            <span>{{ metricValue(row.metricJson, 'fulfill_rate') }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="statDate" label="统计日期" width="120" />
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref, watch } from 'vue';
import { BIcon } from '@/components/common';
import { pageReportSnapshots, type ReportSnapshotDTO } from '@/api/management';

const range = ref();
const cityRank = ref<ReportSnapshotDTO[]>([]); const loading = ref(false);
function metricValue(json: string, key: string) {
    try { return JSON.parse(json || '{}')[key] ?? '-'; } catch { return '-'; }
}
async function load() {
    loading.value = true;
    try {
        const value = range.value as Date[] | undefined;
        cityRank.value = (await pageReportSnapshots({
            pageNum: 1, pageSize: 200, reportType: 1, status: 1,
            startDate: value?.[0]?.toISOString().slice(0, 10), endDate: value?.[1]?.toISOString().slice(0, 10)
        }, '/report/city-rankings')).list;
    } catch {
        cityRank.value = [];
        ElMessage.error('城市排行加载失败');
    } finally { loading.value = false; }
}
watch(range, load);
onMounted(load);
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .act { display: flex; gap: 10px; margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { margin-left: auto; font-size: 12px; color: var(--b1-muted); } }
.rank { display: inline-grid; place-items: center; width: 26px; height: 26px; font-size: 13px; font-weight: 700; color: var(--b1-muted); }
.rank--top { color: #fff; background: var(--b1-brand-grad); border-radius: 8px; }
.move { display: inline-flex; align-items: center; gap: 2px; font-size: 13px; font-weight: 600; }
.move.up { color: var(--b1-ok); }
.move.down { color: var(--b1-danger); }
.move.flat { color: var(--b1-muted); }
</style>
