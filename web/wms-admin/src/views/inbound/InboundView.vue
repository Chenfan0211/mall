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
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { inboundRows, inboundStatusMap } from '@/data/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => inboundRows.filter((r) =>
    (!kw.value || r.inboundNo.includes(kw.value) || r.sourceNo.includes(kw.value) || r.supplier.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.diff { color: var(--b1-danger); font-weight: 650; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.danger-muted { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
