<template>
  <section>
    <h1 class="page-title">对账中心</h1>
    <el-alert type="warning" :closable="false" class="tip">
      <template #title><BIcon name="Info" :size="14" /> 对账结果为只读展示，原始资金流水不会在此页修改</template>
    </el-alert>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="对账单号/业务单号" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in reconStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="load">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>对账差异</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="reconNo" label="对账单号" width="160" />
        <el-table-column prop="bizType" label="对账类型" width="100" />
        <el-table-column prop="bizNo" label="业务单号" width="170" />
        <el-table-column label="预期" width="100"><template #default="{ row }"><span class="mono">¥{{ row.expected }}</span></template></el-table-column>
        <el-table-column label="实际" width="100"><template #default="{ row }"><span class="mono">¥{{ row.actual }}</span></template></el-table-column>
        <el-table-column label="差异" width="100"><template #default="{ row }"><span class="mono" :class="{ bad: row.diff !== '0.00' }">{{ row.diff }}</span></template></el-table-column>
        <el-table-column prop="reason" label="差异原因" min-width="150" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="reconStatus(row.status).text" :type="reconStatus(row.status).type" /></template></el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="msg(row)">查看</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageReconciliations, type ReconciliationBatchDTO } from '@/api/dashboard';

type ReconRow = {
    id: number;
    reconNo: string;
    bizType: string;
    bizNo: string;
    expected: string;
    actual: string;
    diff: string;
    reason: string;
    status: 'pending' | 'handled';
};

const reconStatusMap: Record<ReconRow['status'], { text: string; type: 'danger' | 'ok' }> = {
    pending: { text: '待处理', type: 'danger' as const },
    handled: { text: '已完成', type: 'ok' as const }
};
function reconStatus(status: ReconRow['status']) { return reconStatusMap[status]; }

const kw = ref(''); const status = ref('');
const loading = ref(false);
const sourceRows = ref<ReconRow[]>([]);
const rows = computed(() => sourceRows.value.filter((r) =>
    (!kw.value || r.reconNo.includes(kw.value) || r.bizNo.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function money(value: string | number) { return Number(value || 0).toFixed(2); }
function toRow(item: ReconciliationBatchDTO): ReconRow {
    const total = Number(item.totalAmount || 0);
    const diff = Number(item.diffAmount || 0);
    return {
        id: item.id,
        reconNo: item.reconcileNo,
        bizType: `渠道 ${item.channelType}`,
        bizNo: '-',
        expected: money(total),
        actual: money(total - diff),
        diff: money(diff),
        reason: item.diffCount > 0 ? `${item.diffCount} 笔差异` : '-',
        status: item.status === 30 ? 'handled' : 'pending'
    };
}
async function load() {
    loading.value = true;
    try {
        const result = await pageReconciliations({ pageNum: 1, pageSize: 200, status: status.value || undefined });
        sourceRows.value = result.list.map(toRow);
    } catch {
        sourceRows.value = [];
    } finally {
        loading.value = false;
    }
}
function reset() { kw.value = status.value = ''; load(); }
function msg(row: ReconRow) { ElMessage.info(`对账批次：${row.reconNo}`); }
onMounted(load);
</script>

<style scoped lang="scss">
.tip { margin-bottom: 16px; }
.tip :deep(.el-alert__title) { display: flex; align-items: center; gap: 6px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.bad { color: var(--b1-danger); font-weight: 600; }
</style>
