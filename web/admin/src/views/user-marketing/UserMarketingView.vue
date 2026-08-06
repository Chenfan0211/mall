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
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>用户列表</b><span class="cnt">共 {{ rows.length }} 人</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="nickname" label="昵称" width="110" />
        <el-table-column prop="mobile" label="手机号" width="130" />
        <el-table-column prop="source" label="来源" width="90" />
        <el-table-column label="订单/售后" width="100"><template #default="{ row }"><span class="mono">{{ row.orderCount }}/{{ row.afsCount }}</span></template></el-table-column>
        <el-table-column prop="lastOrder" label="最近下单" width="100" />
        <el-table-column label="风险标签" width="110"><template #default="{ row }"><BTag :text="userRiskMap[row.risk].text" :type="userRiskMap[row.risk].type" /></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="userStatusMap[row.status].text" :type="userStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
            <span class="lnk" @click="mark(row)">风险标记</span>
            <span v-if="row.status === 'active'" class="lnk lnk--danger" @click="toggle(row, '冻结')">冻结</span>
            <span v-else class="lnk" @click="toggle(row, '解冻')">解冻</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-drawer v-model="drawerVisible" :title="current?.nickname" size="500px">
      <div v-if="current">
        <dl class="kv">
          <div><dt>用户编号</dt><dd>{{ current.userNo }}</dd></div>
          <div><dt>手机号</dt><dd>{{ current.mobile }}</dd></div>
          <div><dt>注册来源</dt><dd>{{ current.source }}</dd></div>
          <div><dt>历史订单</dt><dd>{{ current.orderCount }} 单</dd></div>
          <div><dt>售后次数</dt><dd>{{ current.afsCount }} 次</dd></div>
          <div><dt>风险标签</dt><dd><BTag :text="userRiskMap[current.risk].text" :type="userRiskMap[current.risk].type" /></dd></div>
          <div><dt>账号状态</dt><dd><BTag :text="userStatusMap[current.status].text" :type="userStatusMap[current.status].type" /></dd></div>
        </dl>
        <p class="note"><BIcon name="Info" :size="13" /> 第一版不展示积分、优惠券等资产信息</p>
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { users, userRiskMap, userStatusMap, type UserRow } from '@/mock/user';

const kw = ref(''); const risk = ref(''); const status = ref('');
const drawerVisible = ref(false); const current = ref<UserRow>();

const rows = computed(() => users.filter((u) =>
    (!kw.value || u.nickname.includes(kw.value) || u.mobile.includes(kw.value)) &&
    (!risk.value || u.risk === risk.value) &&
    (!status.value || u.status === status.value)));

function reset() { kw.value = risk.value = status.value = ''; }
function openDetail(row: UserRow) { current.value = row; drawerVisible.value = true; }
function mark(row: UserRow) { ElMessage.success(`已更新「${row.nickname}」风险标记（示例）`); }
function toggle(row: UserRow, label: string) {
    ElMessageBox.confirm(`确认${label}用户「${row.nickname}」？`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.success(`已${label}（示例）`)).catch(() => {});
}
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
