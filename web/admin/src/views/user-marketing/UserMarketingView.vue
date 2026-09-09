<template>
  <section>
    <h1 class="page-title">用户中心</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="昵称/手机号" clearable style="width: 200px" />
        <el-select v-model="risk" placeholder="风险标签" clearable style="width: 140px">
          <el-option v-for="(v, k) in userRiskMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <el-select v-model="status" placeholder="账号状态" clearable style="width: 120px">
          <el-option v-for="(v, k) in userStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="query">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>用户列表</b><span class="cnt">共 {{ total }} 人</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="nickname" label="昵称" width="110" />
        <el-table-column prop="mobile" label="手机号" width="130" />
        <el-table-column prop="defaultCityId" label="城市ID" width="100"><template #default="{ row }">{{ row.defaultCityId || '-' }}</template></el-table-column>
        <el-table-column prop="defaultStationId" label="自提点ID" width="110"><template #default="{ row }">{{ row.defaultStationId || '-' }}</template></el-table-column>
        <el-table-column prop="memberLevel" label="会员等级" width="100"><template #default="{ row }">{{ row.memberLevel ?? '-' }}</template></el-table-column>
        <el-table-column label="风险等级" width="110"><template #default="{ row }"><BTag :text="riskMeta(row.riskLevel).text" :type="riskMeta(row.riskLevel).type" /></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMeta(row.status).text" :type="statusMeta(row.status).type" /></template></el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>

    <el-drawer v-model="drawerVisible" :title="current?.nickname" size="500px">
      <div v-if="current">
        <dl class="kv">
          <div><dt>用户编号</dt><dd>{{ current.userNo }}</dd></div>
          <div><dt>手机号</dt><dd>{{ current.mobile }}</dd></div>
          <div><dt>默认城市</dt><dd>{{ current.defaultCityId || '-' }}</dd></div>
          <div><dt>默认自提点</dt><dd>{{ current.defaultStationId || '-' }}</dd></div>
          <div><dt>会员等级</dt><dd>{{ current.memberLevel ?? '-' }}</dd></div>
          <div><dt>风险等级</dt><dd><BTag :text="riskMeta(current.riskLevel).text" :type="riskMeta(current.riskLevel).type" /></dd></div>
          <div><dt>账号状态</dt><dd><BTag :text="statusMeta(current.status).text" :type="statusMeta(current.status).type" /></dd></div>
        </dl>
        <p class="note"><BIcon name="Info" :size="13" /> 第一版不展示积分、优惠券等资产信息</p>
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageAdminUsers, type AdminUserDTO } from '@/api/management';

const kw = ref(''); const risk = ref<number | ''>(''); const status = ref<number | ''>('');
const drawerVisible = ref(false); const current = ref<AdminUserDTO>();
const rows = ref<AdminUserDTO[]>([]); const total = ref(0); const loading = ref(false);
const pageNum = ref(1); const pageSize = 20;
const userRiskMap = { 0: { text: '正常', type: 'ok' }, 1: { text: '关注', type: 'warn' }, 2: { text: '高风险', type: 'danger' } } as const;
const userStatusMap = { 1: { text: '正常', type: 'ok' }, 2: { text: '禁用', type: 'danger' }, 3: { text: '注销', type: 'pri' } } as const;
function riskMeta(value: number) { return userRiskMap[value as keyof typeof userRiskMap] || { text: String(value), type: 'pri' as const }; }
function statusMeta(value: number) { return userStatusMap[value as keyof typeof userStatusMap] || { text: String(value), type: 'pri' as const }; }

async function load() {
    loading.value = true;
    try {
        const result = await pageAdminUsers({ pageNum: pageNum.value, pageSize, keyword: kw.value, riskLevel: risk.value, status: status.value });
        rows.value = result.list;
        total.value = result.total;
    } catch {
        rows.value = [];
        total.value = 0;
        ElMessage.error('用户列表加载失败');
    } finally { loading.value = false; }
}
function query() { pageNum.value = 1; load(); }
function reset() { kw.value = ''; risk.value = ''; status.value = ''; query(); }
function openDetail(row: AdminUserDTO) { current.value = row; drawerVisible.value = true; }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.kv { margin: 0 0 16px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
.note { display: flex; align-items: center; gap: 6px; font-size: 12.5px; color: var(--b1-muted); }
</style>
