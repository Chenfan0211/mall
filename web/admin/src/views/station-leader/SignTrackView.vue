<template>
  <section>
    <h1 class="page-title">签收到店追踪</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="签到单号" clearable style="width: 210px" @keyup.enter="query.pageNum = 1; load()" />
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>签到记录</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="signNo" label="签到单号" width="180" />
        <el-table-column label="自提点" min-width="150"><template #default="{ row }">{{ stationNames[row.stationId] || '-' }}</template></el-table-column>
        <el-table-column label="司机账号 ID" width="120"><template #default="{ row }">{{ row.driverAccountId ?? '-' }}</template></el-table-column>
        <el-table-column label="签到类型" width="100"><template #default="{ row }">{{ row.signType ?? '-' }}</template></el-table-column>
        <el-table-column label="签到时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="订单件数" width="100"><template #default>-</template></el-table-column>
        <el-table-column label="备注" min-width="160"><template #default="{ row }">{{ row.remark || '-' }}</template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar } from '@/components/common';
import { pageDriverSignRecords, pageStations, type DriverSignRecordDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<DriverSignRecordDTO[]>([]);
const total = ref(0);
const stationNames = reactive<Record<number, string>>({});
const filter = reactive<{ keyword?: string }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
function fmt(value?: string) { return value ? value.replace('T', ' ').slice(0, 16) : '-'; }
async function loadStations() {
    const result = await pageStations({ pageNum: 1, pageSize: 200 });
    result.list.forEach((item) => { stationNames[item.id] = item.stationName; });
}
async function load() {
    loading.value = true;
    try {
        const result = await pageDriverSignRecords({ ...query, keyword: filter.keyword });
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
onMounted(() => { loadStations().catch(() => {}); load(); });
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
