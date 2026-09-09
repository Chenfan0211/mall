<template>
  <section>
    <h1 class="page-title">休假管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="休假单号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>休假申请</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="leaveNo" label="休假单号" width="180" />
        <el-table-column label="自提点" min-width="150"><template #default="{ row }">{{ stationNames[row.stationId] || '-' }}</template></el-table-column>
        <el-table-column label="团长" width="120"><template #default="{ row }">{{ leaderNames[row.leaderId] || '-' }}</template></el-table-column>
        <el-table-column label="休假时段" width="280"><template #default="{ row }">{{ period(row) }}</template></el-table-column>
        <el-table-column label="原因" min-width="140"><template #default="{ row }">{{ row.reason || '-' }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.auditStatus]?.text || String(row.auditStatus)" :type="statusMap[row.auditStatus]?.type || 'pri'" /></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageLeaders, pageStationLeaves, pageStations, type StationLeaveDTO } from '@/api/dashboard';

const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' }, 20: { text: '已通过', type: 'ok' }, 30: { text: '已驳回', type: 'danger' }, 40: { text: '已撤回', type: 'pri' }
};
const loading = ref(false);
const rows = ref<StationLeaveDTO[]>([]);
const total = ref(0);
const stationNames = reactive<Record<number, string>>({});
const leaderNames = reactive<Record<number, string>>({});
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
function fmt(value?: string) { return value ? value.replace('T', ' ').slice(0, 16) : '-'; }
function period(row: StationLeaveDTO) { return `${fmt(row.startTime)} 至 ${fmt(row.endTime)}`; }
async function loadBaseData() {
    const [stations, leaders] = await Promise.all([pageStations({ pageNum: 1, pageSize: 200 }), pageLeaders({ pageNum: 1, pageSize: 200 })]);
    stations.list.forEach((item) => { stationNames[item.id] = item.stationName; });
    leaders.list.forEach((item) => { leaderNames[item.id] = item.leaderName; });
}
async function load() {
    loading.value = true;
    try {
        const result = await pageStationLeaves({ ...query, keyword: filter.keyword, auditStatus: filter.status });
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
onMounted(() => { loadBaseData().catch(() => {}); load(); });
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
