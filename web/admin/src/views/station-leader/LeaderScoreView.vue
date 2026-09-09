<template>
  <section>
    <div class="head">
      <h1 class="page-title">团长评分</h1>
    </div>
    <div class="panel">
      <div class="phead"><b><BIcon name="Star" :size="18" /> 评分明细</b><span class="cnt">由真实订单、履约、售后与异常数据聚合</span></div>
      <el-table v-loading="loading" :data="scores" style="width: 100%">
        <el-table-column prop="stationName" label="自提点" width="160"><template #default="{ row }">{{ row.stationName || '-' }}</template></el-table-column>
        <el-table-column prop="leaderName" label="团长" width="100" />
        <el-table-column label="综合评分" width="140">
          <template #default="{ row }">
            <template v-if="hasMetric(row.score)">
              <span class="total" :class="scoreClass(row.score)">{{ row.score }}</span>
              <span class="stars">{{ stars(row.score) }}</span>
            </template>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="签收率" width="150">
          <template #default="{ row }">
            <BProgress v-if="hasMetric(row.fulfillRate)" :pct="row.fulfillRate" :color="row.fulfillRate >= 96 ? 'ok' : row.fulfillRate >= 90 ? 'warn' : 'danger'" />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="totalOrderCount" label="订单数" width="90" />
        <el-table-column prop="afterSaleCount" label="售后数" width="90" />
        <el-table-column label="异常数" width="90"><template #default="{ row }"><span :class="{ bad: row.exceptionCount > 0 }">{{ row.exceptionCount }}</span></template></el-table-column>
        <el-table-column label="趋势" width="90"><template #default>-</template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BIcon, BProgress } from '@/components/common';
import { pageLeaderScores, type LeaderScoreDTO } from '@/api/management';

function hasMetric(v: number | null): v is number { return typeof v === 'number' && Number.isFinite(v); }
function scoreClass(v: number) { return v >= 4.5 ? 'ok' : v >= 4 ? 'warn' : 'bad'; }
function stars(v: number) { const n = Math.round(v); return '★'.repeat(n) + '☆'.repeat(5 - n); }
const scores = ref<LeaderScoreDTO[]>([]); const total = ref(0); const loading = ref(false);
const pageNum = ref(1); const pageSize = 20;
async function load() {
    loading.value = true;
    try {
        const result = await pageLeaderScores({ pageNum: pageNum.value, pageSize });
        scores.value = result.list;
        total.value = result.total;
    } catch {
        scores.value = [];
        total.value = 0;
        ElMessage.error('团长评分加载失败');
    } finally { loading.value = false; }
}
onMounted(load);
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.total { font-size: 18px; font-weight: 700; }
.total.ok { color: var(--b1-ok); } .total.warn { color: var(--b1-warn); } .total.bad { color: var(--b1-danger); }
.stars { margin-left: 6px; font-size: 12px; color: var(--b1-warn); }
.bad { color: var(--b1-danger); font-weight: 600; }
.tr.up { color: var(--b1-ok); } .tr.down { color: var(--b1-danger); } .tr.flat { color: var(--b1-muted); }
</style>
