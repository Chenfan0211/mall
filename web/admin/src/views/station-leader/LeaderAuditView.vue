<template>
  <section>
    <h1 class="page-title">团长审核</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="申请人/手机号" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in leaderAuditStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="query">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>入驻申请</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="applyNo" label="申请单号" width="160" />
        <el-table-column prop="contactName" label="申请人" width="100" />
        <el-table-column prop="contactMobile" label="手机号" width="140" />
        <el-table-column prop="cityId" label="城市ID" width="90" />
        <el-table-column prop="storeAddress" label="服务地址" min-width="180"><template #default="{ row }">{{ row.storeAddress || '-' }}</template></el-table-column>
        <el-table-column prop="storeName" label="门店" width="140"><template #default="{ row }">{{ row.storeName || '-' }}</template></el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="180" />
        <el-table-column label="状态" width="110"><template #default="{ row }"><BTag :text="statusMeta(row.status).text" :type="statusMeta(row.status).type" /></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageLeaderApplications, type LeaderApplicationDTO } from '@/api/management';

const kw = ref(''); const status = ref<number | ''>('');
const rows = ref<LeaderApplicationDTO[]>([]); const total = ref(0); const loading = ref(false);
const pageNum = ref(1); const pageSize = 20;
const leaderAuditStatusMap = { 10: { text: '待审核', type: 'warn' }, 20: { text: '已通过', type: 'ok' }, 30: { text: '已驳回', type: 'danger' }, 40: { text: '已取消', type: 'pri' } } as const;
function statusMeta(value: number) { return leaderAuditStatusMap[value as keyof typeof leaderAuditStatusMap] || { text: String(value), type: 'pri' as const }; }
async function load() {
    loading.value = true;
    try {
        const result = await pageLeaderApplications({ pageNum: pageNum.value, pageSize, keyword: kw.value, status: status.value });
        rows.value = result.list;
        total.value = result.total;
    } catch {
        rows.value = [];
        total.value = 0;
        ElMessage.error('团长申请加载失败');
    } finally { loading.value = false; }
}
function query() { pageNum.value = 1; load(); }
function reset() { kw.value = ''; status.value = ''; query(); }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
