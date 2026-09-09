<template>
  <section>
    <h1 class="page-title">自提点管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="门店名称/编号" clearable style="width: 210px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>自提点列表</b><span class="cnt">共 {{ total }} 个</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="stationName" label="门店名称" min-width="150" />
        <el-table-column label="团长" width="120"><template #default="{ row }">{{ leaderNames[row.id] || '-' }}</template></el-table-column>
        <el-table-column prop="cityId" label="城市 ID" width="100" />
        <el-table-column prop="contactName" label="联系人" width="100" />
        <el-table-column prop="contactMobile" label="联系电话" width="130" />
        <el-table-column prop="businessHours" label="营业时间" min-width="130" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="操作" width="80" fixed="right"><template #default="{ row }"><span class="lnk" @click="openDetail(row)">详情</span></template></el-table-column>
      </el-table>
      <div class="pager"><el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" /></div>
    </div>

    <el-drawer v-model="drawerVisible" :title="current?.stationName" size="520px">
      <dl v-if="current" class="kv">
        <div><dt>门店编号</dt><dd>{{ current.stationNo }}</dd></div>
        <div><dt>团长</dt><dd>{{ leaderNames[current.id] || '-' }}</dd></div>
        <div><dt>城市 ID</dt><dd>{{ current.cityId }}</dd></div>
        <div><dt>地址</dt><dd>{{ current.address || '-' }}</dd></div>
        <div><dt>联系人</dt><dd>{{ current.contactName || '-' }}</dd></div>
        <div><dt>联系电话</dt><dd>{{ current.contactMobile || '-' }}</dd></div>
        <div><dt>营业时间</dt><dd>{{ current.businessHours || '-' }}</dd></div>
      </dl>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageLeaders, pageStations, type StationDTO } from '@/api/dashboard';

const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    1: { text: '营业', type: 'ok' }, 2: { text: '休假', type: 'warn' }, 3: { text: '停用', type: 'danger' }
};
const loading = ref(false);
const rows = ref<StationDTO[]>([]);
const total = ref(0);
const leaderNames = reactive<Record<number, string>>({});
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<StationDTO>();
async function loadLeaders() {
    const result = await pageLeaders({ pageNum: 1, pageSize: 200 });
    result.list.forEach((item) => { if (item.stationId) leaderNames[item.stationId] = item.leaderName; });
}
async function load() {
    loading.value = true;
    try {
        const result = await pageStations({ ...query, keyword: filter.keyword, status: filter.status });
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
function openDetail(row: StationDTO) { current.value = row; drawerVisible.value = true; }
onMounted(() => { loadLeaders().catch(() => {}); load(); });
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
.kv { margin: 0; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
</style>
