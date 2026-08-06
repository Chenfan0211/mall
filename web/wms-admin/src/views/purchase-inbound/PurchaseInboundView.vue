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
        <el-table-column label="状态" width="130"><template #default="{ row }"><BTag :text="purchaseStatusMap[row.status].text" :type="purchaseStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'wait_confirm'" v-perm="'wms:purchase:confirm'" class="lnk" @click="confirmArrival(row)">确认到货计划</span>
            <span v-if="row.status === 'confirmed'" class="lnk" @click="toInbound(row)">生成收货单</span>
            <span v-if="row.status === 'wait_confirm'" class="lnk lnk--danger" @click="closeOrder(row)">关闭</span>
            <span class="lnk" @click="msg('详情 ' + row.poNo)">详情</span>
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
import { purchaseArrivals, purchaseStatusMap, type PurchaseArrival } from '@/mock/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => purchaseArrivals.filter((p) =>
    (!kw.value || p.poNo.includes(kw.value) || p.supplier.includes(kw.value) || p.skuName.includes(kw.value)) &&
    (!status.value || p.status === status.value)));

function reset() { kw.value = status.value = ''; }
function confirmArrival(row: PurchaseArrival) {
    ElMessageBox.confirm(`确认采购单「${row.poNo}」到货计划？确认后进入待到货，供应商送达后可生成收货入库单。`, '确认到货计划', { type: 'warning' })
        .then(() => ElMessage.success('已确认（示例）')).catch(() => {});
}
function toInbound(row: PurchaseArrival) {
    ElMessageBox.confirm(`确认为「${row.poNo}」生成收货入库单？将进入收货入库流程。`, '生成收货单', { type: 'warning' })
        .then(() => ElMessage.success('已生成收货单（示例，见收货入库）')).catch(() => {});
}
function closeOrder(row: PurchaseArrival) {
    ElMessageBox.confirm(`确认关闭采购单「${row.poNo}」？关闭后不再收货。`, '关闭采购单', { type: 'warning' })
        .then(() => ElMessage.success('已关闭（示例）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
