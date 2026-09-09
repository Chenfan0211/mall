<template>
  <section>
    <h1 class="page-title">资金流水</h1>
    <el-alert type="info" :closable="false" class="tip">
      <template #title><BIcon name="Lock" :size="14" /> 资金流水仅供查询与溯源，不提供直接修改金额入口</template>
    </el-alert>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="流水号/业务单号" clearable style="width: 220px" @keyup.enter="query.pageNum = 1; load()" />
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>资金流水</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="flowNo" label="流水号" width="180" />
        <el-table-column prop="bizType" label="业务类型" width="120" />
        <el-table-column prop="bizNo" label="业务单号" min-width="180" />
        <el-table-column label="相关方" width="120"><template #default>-</template></el-table-column>
        <el-table-column label="金额" width="130"><template #default="{ row }"><span class="mono amt">¥{{ money(row.amount) }}</span></template></el-table-column>
        <el-table-column label="流水类型" width="100"><template #default="{ row }">{{ row.flowType ?? '-' }}</template></el-table-column>
        <el-table-column label="记录时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="100" fixed="right"><template #default="{ row }"><span class="lnk" @click="trace(row)">溯源</span></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BIcon } from '@/components/common';
import { pageFinanceFlows, type FinanceAccountFlowDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<FinanceAccountFlowDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });

function money(value?: string) { return value == null ? '-' : Number(value).toFixed(2); }
function fmt(value?: string) { return value ? value.replace('T', ' ').slice(0, 16) : '-'; }
async function load() {
    loading.value = true;
    try {
        const result = await pageFinanceFlows({ ...query, keyword: filter.keyword });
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
function reset() { filter.keyword = undefined; query.pageNum = 1; load(); }
function trace(row: FinanceAccountFlowDTO) { ElMessage.info(`关联业务单据：${row.bizNo || '-'}`); }
onMounted(load);
</script>

<style scoped lang="scss">
.tip { margin-bottom: 16px; }
.tip :deep(.el-alert__title) { display: flex; align-items: center; gap: 6px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.amt { font-weight: 600; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
