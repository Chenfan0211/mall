<template>
  <section>
    <h1 class="page-title">供应商售后</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="售后单号/订单号" clearable style="width: 220px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 150px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions><el-button @click="reset">重置</el-button><el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button></template>
      </BFilterBar>
      <div class="phead"><b>供应商售后单</b><span class="cnt">共 {{ total }} 单</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="afterSaleNo" label="售后单号" width="180" />
        <el-table-column label="供应商" width="120"><template #default>-</template></el-table-column>
        <el-table-column label="商品" width="140"><template #default>-</template></el-table-column>
        <el-table-column label="类型" width="110"><template #default="{ row }">{{ typeMap[row.afterSaleType] || row.afterSaleType }}</template></el-table-column>
        <el-table-column label="责任方" width="100"><template #default="{ row }">{{ row.responsibilityType ?? '-' }}</template></el-table-column>
        <el-table-column label="退回量" width="80"><template #default>-</template></el-table-column>
        <el-table-column label="退款金额" width="110"><template #default="{ row }"><span class="mono">¥{{ money(row.refundAmount) }}</span></template></el-table-column>
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageAfterSales, type AfterSaleDTO } from '@/api/dashboard';

const typeMap: Record<number, string> = { 10: '仅退款', 20: '退货退款' };
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' }, 20: { text: '处理中', type: 'pri' }, 30: { text: '已退款', type: 'ok' }, 40: { text: '已关闭', type: 'danger' }
};
const loading = ref(false); const rows = ref<AfterSaleDTO[]>([]); const total = ref(0);
const filter = reactive<{ keyword?: string; status?: number }>({}); const query = reactive({ pageNum: 1, pageSize: 10 });
function money(value: string) { return Number(value || 0).toFixed(2); }
async function load() {
    loading.value = true;
    try {
        const result = await pageAfterSales({ ...query, keyword: filter.keyword, status: filter.status, supplierScope: 1 });
        rows.value = result.list; total.value = result.total;
    } catch { rows.value = []; total.value = 0; } finally { loading.value = false; }
}
function onPage(page: number) { query.pageNum = page; load(); }
function reset() { filter.keyword = undefined; filter.status = undefined; query.pageNum = 1; load(); }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
