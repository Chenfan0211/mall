<template>
  <section>
    <h1 class="page-title">波次拣货</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="拣货单 / 波次 / 线路" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in pickStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>波次拣货任务</b><span class="cnt">按波次拣货 → 复检 → 完成；缺货须先处理，不允许带缺货直接完成</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="pickNo" label="拣货单号" width="160" />
        <el-table-column prop="waveNo" label="波次号" width="160" />
        <el-table-column prop="line" label="配送线路" width="120" />
        <el-table-column prop="picker" label="拣货员" width="110" />
        <el-table-column label="应拣" width="80"><template #default="{ row }"><span class="mono">{{ row.requiredQty }}</span></template></el-table-column>
        <el-table-column label="实拣" width="80"><template #default="{ row }"><span class="mono">{{ row.actualQty }}</span></template></el-table-column>
        <el-table-column label="缺货" width="80"><template #default="{ row }"><span class="mono" :class="{ danger: row.shortageQty > 0 }">{{ row.shortageQty }}</span></template></el-table-column>
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="pickStatusMap[row.status].text" :type="pickStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'picking' || row.status === 'reinspect'" link type="primary" @click="finish(row)">完成拣货</el-button>
            <span v-else-if="row.status === 'shortage'" class="muted danger-muted">缺货待处理</span>
            <span v-else class="muted">无需操作</span>
            <span class="muted">明细只读</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { ElMessageBox } from 'element-plus/es/components/message-box/index.mjs';
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pickRows, pickStatusMap, type PickRow } from '@/data/wms';
import { completePick } from '@/api/wms';
import { useSessionStore } from '@/store/session';

const kw = ref(''); const status = ref('');
const session = useSessionStore();
const rows = computed(() => pickRows.filter((r) =>
    (!kw.value || r.pickNo.includes(kw.value) || r.waveNo.includes(kw.value) || r.line.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
async function finish(row: PickRow) {
    if (Number(row.shortageQty) > 0) { ElMessage.warning('存在缺货，请先处理缺货再完成'); return; }
    ElMessageBox.confirm(`「${row.pickNo}」复检通过并完成拣货？`, '复检通过', { type: 'warning' })
        .then(async () => {
            await completePick(row.id, { accountId: session.accountId, idempotentKey: `wms-pick-${row.id}-${Date.now()}`, actualQty: Number(row.actualQty) });
            ElMessage.success('拣货已完成');
            window.location.reload();
        }).catch(() => {});
}
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.danger { color: var(--b1-danger); font-weight: 650; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.danger-muted { color: var(--b1-danger); }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
