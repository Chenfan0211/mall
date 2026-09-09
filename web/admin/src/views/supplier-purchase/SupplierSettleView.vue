<template>
  <section>
    <div class="head">
      <h1 class="page-title">供应商结算</h1>
    </div>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="结算单号/供应商" clearable style="width: 220px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>结算单</b><span class="cnt">共 {{ total }} 单</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="detail">
              <div class="detail__i"><span>采购金额</span><b class="mono">¥{{ money(row.purchaseAmount) }}</b></div>
              <div class="detail__i deduct"><span>差异金额</span><b class="mono">¥{{ money(row.diffAmount) }}</b></div>
              <div class="detail__i final"><span>应付金额</span><b class="mono">¥{{ money(row.payableAmount) }}</b></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="settlementNo" label="结算单号" width="180" />
        <el-table-column label="供应商" min-width="150"><template #default="{ row }">{{ supplierNames[row.supplierId] || '-' }}</template></el-table-column>
        <el-table-column label="结算周期" width="190"><template #default="{ row }">{{ period(row) }}</template></el-table-column>
        <el-table-column label="采购金额" width="130"><template #default="{ row }"><span class="mono">¥{{ money(row.purchaseAmount) }}</span></template></el-table-column>
        <el-table-column label="应付金额" width="130"><template #default="{ row }"><span class="mono strong">¥{{ money(row.payableAmount) }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageSupplierProfiles, pageSupplierSettlements, type SupplierSettlementDTO } from '@/api/dashboard';

const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待结算', type: 'warn' }, 20: { text: '结算中', type: 'pri' }, 30: { text: '已结算', type: 'ok' }, 40: { text: '异常', type: 'danger' }
};
const loading = ref(false);
const rows = ref<SupplierSettlementDTO[]>([]);
const total = ref(0);
const supplierNames = reactive<Record<number, string>>({});
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
function money(value: string | number) { return Number(value || 0).toFixed(2); }
function period(row: SupplierSettlementDTO) { return row.periodStartDate || row.periodEndDate ? `${row.periodStartDate || '-'} 至 ${row.periodEndDate || '-'}` : '-'; }
async function loadSuppliers() {
    const result = await pageSupplierProfiles({ pageNum: 1, pageSize: 200 });
    result.list.forEach((item) => { supplierNames[item.id] = item.supplierName; });
}
async function load() {
    loading.value = true;
    try {
        const result = await pageSupplierSettlements({ ...query, keyword: filter.keyword, status: filter.status });
        rows.value = result.list;
        total.value = result.total;
    } catch {
        rows.value = [];
        total.value = 0;
    } finally {
        loading.value = false;
    }
}
function onPage(page: number) { query.pageNum = page; load(); }
function reset() { filter.keyword = undefined; filter.status = undefined; query.pageNum = 1; load(); }
onMounted(() => { loadSuppliers().catch(() => {}); load(); });
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.detail { display: flex; flex-wrap: wrap; gap: 12px; padding: 16px 40px; }
.detail__i { display: flex; flex-direction: column; gap: 5px; padding: 12px 18px; min-width: 130px; background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 8px; span { font-size: 12px; color: var(--b1-muted); } b { font-size: 15px; } }
.detail__i.deduct b { color: var(--b1-danger); }
.detail__i.final { background: var(--b1-pri-soft); border-color: var(--b1-pri); b { color: var(--b1-pri); } }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
