<template>
  <section>
    <h1 class="page-title">采购到仓</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="采购单号 / 供应商 / 商品" clearable style="width: 240px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px">
          <el-option v-for="(v, k) in purchaseStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>采购到仓协同</b><span class="cnt">共 {{ rows.length }} 单；确认后进入待到货，到货生成收货入库单</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="poNo" label="采购单号" width="160" />
        <el-table-column prop="supplier" label="供应商" width="120" />
        <el-table-column prop="skuName" label="商品" min-width="160" />
        <el-table-column label="计划量" width="110"><template #default="{ row }"><span class="mono">{{ row.planQty }} {{ row.unit }}</span></template></el-table-column>
        <el-table-column prop="planArrive" label="计划到货" width="130" />
        <el-table-column prop="warehouse" label="收货仓" width="120" />
        <el-table-column label="状态" width="130"><template #default="{ row }"><BTag :text="getPurchaseStatus(row.status).text" :type="getPurchaseStatus(row.status).type" /></template></el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { purchaseArrivals, purchaseStatusMap, type StatusMeta } from '@/data/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => purchaseArrivals.filter((p) =>
    (!kw.value || p.poNo.includes(kw.value) || p.supplier.includes(kw.value) || p.skuName.includes(kw.value)) &&
    (!status.value || p.status === status.value)));

function reset() { kw.value = status.value = ''; }
function getPurchaseStatus(value: string): StatusMeta {
    return purchaseStatusMap[value] ?? { text: value || '未知状态', type: 'warn' };
}
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.danger-muted { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
