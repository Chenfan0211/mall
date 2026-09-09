<template>
  <section>
    <h1 class="page-title">配送线路</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="配送单 / 线路 / 司机" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in deliveryStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>配送单</b><span class="cnt">出库后按线路配送，司机到自提点签到 → 自提点签收；进度只读跟踪</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="deliveryNo" label="配送单号" width="160" />
        <el-table-column prop="line" label="配送线路" width="130" />
        <el-table-column prop="driver" label="司机" width="100" />
        <el-table-column prop="deliveryDate" label="配送日" width="100" />
        <el-table-column label="签收进度" min-width="200">
          <template #default="{ row }">
            <div class="prog">
              <BProgress :pct="pct(row)" :color="row.signedCount === row.stationCount ? 'ok' : 'pri'" :show-text="false" />
              <span class="mono">{{ row.signedCount }}/{{ row.stationCount }} 自提点</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110"><template #default="{ row }"><BTag :text="deliveryStatusMap[row.status].text" :type="deliveryStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="track(row)">线路跟踪</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon, BProgress } from '@/components/common';
import { deliveryRows, deliveryStatusMap, type DeliveryRow } from '@/data/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => deliveryRows.filter((r) =>
    (!kw.value || r.deliveryNo.includes(kw.value) || r.line.includes(kw.value) || r.driver.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function pct(row: DeliveryRow) {
    const total = Number(row.stationCount); const signed = Number(row.signedCount);
    return Number.isFinite(total) && total > 0 && Number.isFinite(signed) ? Math.round((signed / total) * 100) : 0;
}
function reset() { kw.value = status.value = ''; }
function track(row: DeliveryRow) { ElMessage.info(`${row.deliveryNo} 暂无线路轨迹接口`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.prog { display: flex; align-items: center; gap: 10px; .mono { font-size: 12px; color: var(--b1-muted); white-space: nowrap; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
