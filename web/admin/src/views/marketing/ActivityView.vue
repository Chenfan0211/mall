<template>
  <section>
    <div class="head">
      <h1 class="page-title">活动运营</h1>
    </div>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="活动名称" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in activityStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="query">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>运营位</b><span class="cnt">共 {{ total }} 个</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="activityName" label="活动名称" min-width="150" />
        <el-table-column prop="positionCode" label="展示位置" width="140"><template #default="{ row }">{{ row.positionCode || '-' }}</template></el-table-column>
        <el-table-column label="类型" width="100"><template #default="{ row }">{{ typeName(row.activityType) }}</template></el-table-column>
        <el-table-column label="有效期" width="280"><template #default="{ row }">{{ row.startTime || '-' }} ~ {{ row.endTime || '-' }}</template></el-table-column>
        <el-table-column label="商品数" width="90"><template #default>-</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMeta(row.status).text" :type="statusMeta(row.status).type" /></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageActivities, type ActivityDTO } from '@/api/management';

const kw = ref(''); const status = ref<number | ''>('');
const rows = ref<ActivityDTO[]>([]); const total = ref(0); const loading = ref(false);
const pageNum = ref(1); const pageSize = 20;
const activityStatusMap = { 10: { text: '草稿', type: 'pri' }, 20: { text: '已发布', type: 'ok' }, 30: { text: '已下线', type: 'danger' } } as const;
function statusMeta(value: number) { return activityStatusMap[value as keyof typeof activityStatusMap] || { text: String(value), type: 'pri' as const }; }
function typeName(value: number) { return ({ 1: 'Banner', 2: '活动入口', 3: '专题页' } as Record<number, string>)[value] || '-'; }
async function load() {
    loading.value = true;
    try {
        const result = await pageActivities({ pageNum: pageNum.value, pageSize, keyword: kw.value, status: status.value });
        rows.value = result.list;
        total.value = result.total;
    } catch {
        rows.value = [];
        total.value = 0;
        ElMessage.error('活动列表加载失败');
    } finally { loading.value = false; }
}
function query() { pageNum.value = 1; load(); }
function reset() { kw.value = ''; status.value = ''; query(); }
onMounted(load);
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
