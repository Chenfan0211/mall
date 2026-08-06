<template>
  <section>
    <h1 class="page-title">收货入库</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="入库单号 / 来源单 / 供应商" clearable style="width: 240px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px">
          <el-option v-for="(v, k) in inboundStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>收货入库单</b><span class="cnt">共 {{ rows.length }} 单；实收≠应收进入差异待确认，确认后生成上架任务与入库流水</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="inboundNo" label="入库单号" width="160" />
        <el-table-column prop="sourceNo" label="来源单号" width="160" />
        <el-table-column prop="supplier" label="供应商" width="110" />
        <el-table-column prop="skuName" label="商品" min-width="150" />
        <el-table-column label="应收 / 实收" width="130">
          <template #default="{ row }">
            <span class="mono">{{ row.planQty }} / </span>
            <span class="mono" :class="{ diff: row.receiveQty !== row.planQty && row.status !== 'wait_receive' }">{{ row.receiveQty }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="receiveTime" label="收货时间" width="130" />
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="inboundStatusMap[row.status].text" :type="inboundStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'wait_receive' || row.status === 'receiving'" class="lnk" @click="receive(row)">收货回执</span>
            <span v-if="row.status === 'diff'" class="lnk lnk--danger" @click="confirmDiff(row)">确认差异</span>
            <span class="lnk" @click="msg('明细 ' + row.inboundNo)">明细</span>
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
import { inboundRows, inboundStatusMap, type InboundRow } from '@/mock/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => inboundRows.filter((r) =>
    (!kw.value || r.inboundNo.includes(kw.value) || r.sourceNo.includes(kw.value) || r.supplier.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
function receive(row: InboundRow) {
    ElMessageBox.prompt(`录入「${row.skuName}」实收数量（应收 ${row.planQty}）`, '收货回执', {
        inputValue: String(row.planQty), inputPattern: /^\d+$/, inputErrorMessage: '请输入数字'
    }).then(({ value }) => {
        const n = Number(value);
        if (n === row.planQty) ElMessage.success('收货完成，已入库（示例）');
        else ElMessage.warning(`实收 ${n} 与应收 ${row.planQty} 不一致，转差异待确认（示例）`);
    }).catch(() => {});
}
function confirmDiff(row: InboundRow) {
    ElMessageBox.confirm(`「${row.inboundNo}」实收 ${row.receiveQty} / 应收 ${row.planQty}，差异 ${row.planQty - row.receiveQty}。确认按实收入库并记差异？差异将同步供应商送货单核对。`, '确认差异收货', { type: 'warning' })
        .then(() => ElMessage.success('已确认差异并按实收入库（示例）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.diff { color: var(--b1-danger); font-weight: 650; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
