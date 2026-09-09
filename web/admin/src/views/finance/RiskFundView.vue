<template>
  <section>
    <h1 class="page-title">异常资金</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="异常单号/标题" clearable style="width: 220px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>异常资金清单</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="exceptionNo" label="异常单号" width="180" />
        <el-table-column prop="title" label="异常标题" min-width="180" />
        <el-table-column label="相关方" width="120"><template #default="{ row }">{{ row.ownerAccountId ?? '-' }}</template></el-table-column>
        <el-table-column label="异常金额" width="120"><template #default>-</template></el-table-column>
        <el-table-column prop="description" label="异常原因" min-width="180"><template #default="{ row }">{{ row.description || '-' }}</template></el-table-column>
        <el-table-column label="发现时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageOperationExceptions, type ExceptionRecordDTO } from '@/api/dashboard';

const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    0: { text: '待处理', type: 'danger' }, 1: { text: '处理中', type: 'warn' }, 2: { text: '已关闭', type: 'ok' }
};
const loading = ref(false);
const rows = ref<ExceptionRecordDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
function fmt(value?: string) { return value ? value.replace('T', ' ').slice(0, 16) : '-'; }
async function load() {
    loading.value = true;
    try {
        const result = await pageOperationExceptions({ ...query, keyword: filter.keyword, status: filter.status, sourceModule: 'FINANCE' });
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
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
