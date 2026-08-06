<template>
  <section>
    <h1 class="page-title">对账中心</h1>
    <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 12px"
      title="示例数据：对账接口（mall-finance 对账/差异查询）暂未开放，页面为演示态，接口就绪后接入。" />
    <el-alert type="warning" :closable="false" class="tip">
      <template #title><BIcon name="Info" :size="14" /> 差异处理不修改原始资金流水，仅可转异常中心或生成调整流水</template>
    </el-alert>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="对账单号/业务单号" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in reconStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>对账差异</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="reconNo" label="对账单号" width="160" />
        <el-table-column prop="bizType" label="对账类型" width="100" />
        <el-table-column prop="bizNo" label="业务单号" width="170" />
        <el-table-column label="预期" width="100"><template #default="{ row }"><span class="mono">¥{{ row.expected }}</span></template></el-table-column>
        <el-table-column label="实际" width="100"><template #default="{ row }"><span class="mono">¥{{ row.actual }}</span></template></el-table-column>
        <el-table-column label="差异" width="100"><template #default="{ row }"><span class="mono" :class="{ bad: row.diff !== '0.00' }">{{ row.diff }}</span></template></el-table-column>
        <el-table-column prop="reason" label="差异原因" min-width="150" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="reconStatusMap[row.status].text" :type="reconStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'pending'">
              <span class="lnk lnk--danger" @click="toException(row)">转异常</span>
              <span class="lnk" @click="adjust(row)">调整流水</span>
            </template>
            <span v-else class="lnk" @click="msg(row)">查看</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { useRouter } from 'vue-router';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { recons, reconStatusMap, type ReconRow } from '@/mock/finance';

const router = useRouter();
const kw = ref(''); const status = ref('');
const rows = computed(() => recons.filter((r) =>
    (!kw.value || r.reconNo.includes(kw.value) || r.bizNo.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
function toException(row: ReconRow) {
    ElMessage.success(`已转异常中心：${row.reconNo}`);
    setTimeout(() => router.push('/finance/risk-fund'), 500);
}
function adjust(row: ReconRow) { ElMessage.success(`已生成调整流水（不改原流水）：${row.reconNo}（示例）`); }
function msg(row: ReconRow) { ElMessage.info(`查看对账单 ${row.reconNo}（示例）`); }
</script>

<style scoped lang="scss">
.tip { margin-bottom: 16px; }
.tip :deep(.el-alert__title) { display: flex; align-items: center; gap: 6px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.bad { color: var(--b1-danger); font-weight: 600; }
</style>
