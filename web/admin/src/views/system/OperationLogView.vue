<template>
  <section>
    <h1 class="page-title">操作日志</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="操作人 / 对象" clearable style="width: 200px" />
        <el-select v-model="mod" placeholder="全部模块" clearable style="width: 150px">
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-checkbox v-model="onlyRisk">仅看高风险动作</el-checkbox>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="query"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>操作留痕</b><span class="cnt">共 {{ total }} 条；高风险动作（发布/下架/退款/分账/提现/库存/导出）标红</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="createTime" label="时间" width="170" />
        <el-table-column prop="accountId" label="操作账号" width="110"><template #default="{ row }">{{ row.accountId || '-' }}</template></el-table-column>
        <el-table-column prop="moduleCode" label="模块" width="130" />
        <el-table-column label="动作" width="130">
          <template #default="{ row }">
            <span :class="{ risk: isHighRisk(row.actionCode) }">{{ row.actionName }}</span>
            <BIcon v-if="isHighRisk(row.actionCode)" name="ShieldAlert" :size="13" class="rk" />
          </template>
        </el-table-column>
        <el-table-column label="操作对象" min-width="220"><template #default="{ row }">{{ row.bizNo || row.bizType || '-' }}</template></el-table-column>
        <el-table-column prop="ip" label="IP" width="120"><template #default="{ row }"><span class="code">{{ row.ip }}</span></template></el-table-column>
        <el-table-column label="结果" width="90"><template #default="{ row }">{{ row.resultStatus === 1 ? '成功' : '失败' }}</template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref } from 'vue';
import { BFilterBar, BIcon } from '@/components/common';
import { pageSystemOperationLogs, type SystemOperationLogDTO } from '@/api/management';

const kw = ref(''); const mod = ref(''); const onlyRisk = ref(false);
const allRows = ref<SystemOperationLogDTO[]>([]);
const rows = computed(() => onlyRisk.value ? allRows.value.filter((row) => isHighRisk(row.actionCode)) : allRows.value);
const modules = computed(() => [...new Set(allRows.value.map((row) => row.moduleCode))]);
const loading = ref(false); const total = ref(0); const pageNum = ref(1); const pageSize = 20;
const riskActions = ['publish', 'offline', 'refund', 'split', 'withdraw', 'inventory', 'export'];
function isHighRisk(action?: string) { return riskActions.some((item) => action?.toLowerCase().includes(item)); }
async function load() {
    loading.value = true;
    try {
        const result = await pageSystemOperationLogs({ pageNum: pageNum.value, pageSize, keyword: kw.value, moduleCode: mod.value });
        allRows.value = result.list;
        total.value = result.total;
    } catch {
        allRows.value = [];
        total.value = 0;
        ElMessage.error('操作日志加载失败');
    } finally { loading.value = false; }
}
function query() { pageNum.value = 1; load(); }
function reset() { kw.value = mod.value = ''; onlyRisk.value = false; query(); }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.risk { font-weight: 650; color: var(--b1-danger); }
.rk { margin-left: 4px; color: var(--b1-danger); vertical-align: -2px; }
.code { font-size: 12px; color: var(--b1-muted); font-family: var(--b1-mono, monospace); }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
