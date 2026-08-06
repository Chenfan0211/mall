<template>
  <section>
    <h1 class="page-title">分账中心</h1>
    <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 12px"
      title="示例数据：分账流水接口（mall-finance / fin_split_flow）暂未开放，页面为演示态，接口就绪后接入。" />
    <el-alert type="info" :closable="false" class="tip">
      <template #title><BIcon name="Lock" :size="14" /> 资金流水仅供查询与溯源，不提供直接修改金额入口</template>
    </el-alert>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="流水号/业务单号" clearable style="width: 200px" />
        <el-input v-model="party" placeholder="相关方" clearable style="width: 130px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 120px">
          <el-option v-for="(v, k) in flowStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>资金流水</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="flowNo" label="流水号" width="160" />
        <el-table-column prop="bizType" label="业务类型" width="100" />
        <el-table-column prop="bizNo" label="业务单号" width="170" />
        <el-table-column prop="party" label="相关方" width="130" />
        <el-table-column label="金额" width="130">
          <template #default="{ row }"><span class="mono amt" :class="row.direction">{{ row.direction === 'in' ? '+' : '-' }}¥{{ row.amount }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="flowStatusMap[row.status].text" :type="flowStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column prop="time" label="记录时间" width="130" />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }"><span class="lnk" @click="trace(row)">溯源</span></template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { flows, flowStatusMap, type FlowRow } from '@/mock/finance';

const kw = ref(''); const party = ref(''); const status = ref('');
const rows = computed(() => flows.filter((f) =>
    (!kw.value || f.flowNo.includes(kw.value) || f.bizNo.includes(kw.value)) &&
    (!party.value || f.party.includes(party.value)) &&
    (!status.value || f.status === status.value)));

function reset() { kw.value = party.value = status.value = ''; }
function trace(row: FlowRow) { ElMessage.info(`溯源流水 ${row.flowNo} → 关联单据 ${row.bizNo}（示例）`); }
</script>

<style scoped lang="scss">
.tip { margin-bottom: 16px; }
.tip :deep(.el-alert__title) { display: flex; align-items: center; gap: 6px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.amt { font-weight: 600; }
.amt.in { color: var(--b1-ok); }
.amt.out { color: var(--b1-danger); }
</style>
