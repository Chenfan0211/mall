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
            <span v-if="row.status === 'picking'" class="lnk" @click="reinspect(row)">提交复检</span>
            <span v-if="row.status === 'reinspect'" class="lnk" @click="finish(row)">复检通过</span>
            <span v-if="row.status === 'shortage'" class="lnk lnk--danger" @click="handleShortage(row)">处理缺货</span>
            <span class="lnk" @click="msg('明细 ' + row.pickNo)">明细</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pickRows, pickStatusMap, type PickRow } from '@/mock/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => pickRows.filter((r) =>
    (!kw.value || r.pickNo.includes(kw.value) || r.waveNo.includes(kw.value) || r.line.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
function reinspect(row: PickRow) {
    ElMessageBox.confirm(`「${row.pickNo}」提交复检？复检通过后方可进入装车环节。`, '提交复检', { type: 'warning' })
        .then(() => ElMessage.success('已提交复检（示例）')).catch(() => {});
}
function finish(row: PickRow) {
    if (row.shortageQty > 0) { ElMessage.warning('存在缺货，请先处理缺货再完成'); return; }
    ElMessageBox.confirm(`「${row.pickNo}」复检通过并完成拣货？`, '复检通过', { type: 'warning' })
        .then(() => ElMessage.success('拣货已完成（示例）')).catch(() => {});
}
function handleShortage(row: PickRow) {
    ElMessageBox.confirm(`「${row.pickNo}」缺货 ${row.shortageQty}，处理方式将同步至运营缺货中心并触发补货 / 部分履约，不允许带缺货直接完成。`, '处理缺货', { type: 'warning' })
        .then(() => ElMessage.success('已提交缺货处理（示例，同步缺货中心）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.danger { color: var(--b1-danger); font-weight: 650; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
