<template>
  <section>
    <div class="head">
      <h1 class="page-title">团长评分</h1>
      <el-button type="primary" @click="exportData"><BIcon name="Download" :size="16" /> 导出评分</el-button>
    </div>
    <div class="panel">
      <div class="phead"><b><BIcon name="Star" :size="18" /> 评分明细</b><span class="cnt">按签收率/缺货率/评价/休假频率/异常综合计算</span></div>
      <el-table :data="scores" style="width: 100%">
        <el-table-column prop="station" label="自提点" width="140" />
        <el-table-column prop="leader" label="团长" width="90" />
        <el-table-column label="综合评分" width="140">
          <template #default="{ row }">
            <span class="total" :class="scoreClass(row.total)">{{ row.total }}</span>
            <span class="stars">{{ stars(row.total) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="签收率" width="150">
          <template #default="{ row }"><BProgress :pct="row.signRate" :color="row.signRate >= 96 ? 'ok' : row.signRate >= 90 ? 'warn' : 'danger'" /></template>
        </el-table-column>
        <el-table-column label="缺货率" width="90"><template #default="{ row }"><span :class="{ bad: row.shortageRate > 3 }">{{ row.shortageRate }}%</span></template></el-table-column>
        <el-table-column label="评价分" width="90"><template #default="{ row }">{{ row.reviewScore }}</template></el-table-column>
        <el-table-column label="休假次数" width="90"><template #default="{ row }">{{ row.leaveFreq }}</template></el-table-column>
        <el-table-column label="异常数" width="90"><template #default="{ row }"><span :class="{ bad: row.exceptionCount > 0 }">{{ row.exceptionCount }}</span></template></el-table-column>
        <el-table-column label="趋势" width="90">
          <template #default="{ row }">
            <span v-if="row.trend === 'up'" class="tr up"><BIcon name="TrendingUp" :size="16" /></span>
            <span v-else-if="row.trend === 'down'" class="tr down"><BIcon name="TrendingDown" :size="16" /></span>
            <span v-else class="tr flat"><BIcon name="Minus" :size="16" /></span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }"><span class="lnk" @click="detail(row)">评分明细</span></template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { BIcon, BProgress } from '@/components/common';
import { scores, type ScoreRow } from '@/mock/station';

function scoreClass(v: number) { return v >= 4.5 ? 'ok' : v >= 4 ? 'warn' : 'bad'; }
function stars(v: number) { const n = Math.round(v); return '★'.repeat(n) + '☆'.repeat(5 - n); }
function exportData() { ElMessage.success('评分数据导出中（示例）'); }
function detail(row: ScoreRow) { ElMessage.info(`查看「${row.station}」评分明细与历史时间线（示例）`); }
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
