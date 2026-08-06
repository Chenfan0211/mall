<template>
  <section>
    <h1 class="page-title">装车出库</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="装车单 / 波次 / 线路" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px">
          <el-option v-for="(v, k) in loadingStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead">
        <b>装车单</b>
        <span class="cnt"><BIcon name="ShieldAlert" :size="13" /> 红线：装车完成前，司机不得打卡发车；发车即触发出库</span>
      </div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="loadingNo" label="装车单号" width="160" />
        <el-table-column prop="waveNo" label="波次号" width="160" />
        <el-table-column prop="line" label="配送线路" width="120" />
        <el-table-column prop="driver" label="司机" width="100" />
        <el-table-column label="应装" width="80"><template #default="{ row }"><span class="mono">{{ row.requiredQty }}</span></template></el-table-column>
        <el-table-column label="实装" width="80"><template #default="{ row }"><span class="mono">{{ row.actualQty || '-' }}</span></template></el-table-column>
        <el-table-column prop="loadTime" label="装车时间" width="130" />
        <el-table-column label="状态" width="130"><template #default="{ row }"><BTag :text="loadingStatusMap[row.status].text" :type="loadingStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'wait_load'" class="lnk" @click="startLoad(row)">开始装车</span>
            <span v-if="row.status === 'loading'" class="lnk" @click="finishLoad(row)">装车完成</span>
            <span v-if="row.status === 'loaded'" v-perm="'wms:loading:dispatch'" class="lnk lnk--go" @click="depart(row)">确认发车出库</span>
            <span v-if="row.status === 'outbound'" class="muted">已发车</span>
            <span class="lnk" @click="msg('明细 ' + row.loadingNo)">明细</span>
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
import { loadingRows, loadingStatusMap, type LoadingRow } from '@/mock/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => loadingRows.filter((r) =>
    (!kw.value || r.loadingNo.includes(kw.value) || r.waveNo.includes(kw.value) || r.line.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
function startLoad(row: LoadingRow) {
    ElMessageBox.confirm(`「${row.loadingNo}」开始装车？`, '开始装车', { type: 'warning' })
        .then(() => ElMessage.success('已开始装车（示例）')).catch(() => {});
}
function finishLoad(row: LoadingRow) {
    ElMessageBox.confirm(`「${row.loadingNo}」确认装车完成？完成后司机方可发车。`, '装车完成', { type: 'warning' })
        .then(() => ElMessage.success('已装车待发（示例）')).catch(() => {});
}
function depart(row: LoadingRow) {
    if (row.status !== 'loaded') { ElMessage.error('装车未完成，禁止发车出库'); return; }
    ElMessageBox.confirm(`「${row.loadingNo}」确认司机发车出库？将生成出库单并扣减库存、记录发车打卡。`, '确认发车出库', { type: 'warning' })
        .then(() => ElMessage.success('已发车出库（示例，留痕）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { display: inline-flex; align-items: center; gap: 4px; font-size: 12px; color: var(--b1-danger); } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--go { color: var(--b1-ok); font-weight: 650; }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.lnk:hover { text-decoration: underline; }
</style>
