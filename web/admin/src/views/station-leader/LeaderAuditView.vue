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
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>入驻申请</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="applyNo" label="申请单号" width="160" />
        <el-table-column prop="name" label="申请人" width="90" />
        <el-table-column prop="mobile" label="手机号" width="130" />
        <el-table-column prop="city" label="城市" width="80" />
        <el-table-column prop="address" label="服务地址" min-width="180" />
        <el-table-column label="预估会员" width="100"><template #default="{ row }"><span class="mono">{{ row.members }}</span></template></el-table-column>
        <el-table-column prop="applyTime" label="申请时间" width="120" />
        <el-table-column label="状态" width="110"><template #default="{ row }"><BTag :text="leaderAuditStatusMap[row.status].text" :type="leaderAuditStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'pending'">
              <span class="lnk" @click="act(row, '通过')">通过</span>
              <span class="lnk lnk--danger" @click="act(row, '驳回')">驳回</span>
              <span class="lnk" @click="act(row, '需补资料')">补资料</span>
              <span class="lnk" @click="act(row, '转交')">转交</span>
            </template>
            <span v-else class="lnk" @click="act(row, '查看')">查看</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BTag } from '@/components/common';
import { leaderAudits, leaderAuditStatusMap, type LeaderAuditRow } from '@/mock/station';

const kw = ref(''); const status = ref('');
const rows = computed(() => leaderAudits.filter((a) =>
    (!kw.value || a.name.includes(kw.value) || a.mobile.includes(kw.value)) &&
    (!status.value || a.status === status.value)));

function reset() { kw.value = status.value = ''; }
function act(row: LeaderAuditRow, label: string) { ElMessage.success(`${label}：${row.name} 的申请（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
