<template>
  <section>
    <div class="head">
      <h1 class="page-title">风控规则</h1>
    </div>
    <div class="panel">
      <div class="phead"><b><BIcon name="ShieldCheck" :size="18" /> 资金与风控规则</b><span class="cnt">阈值与动作配置</span></div>
      <el-table v-loading="loading" :data="riskRules" style="width: 100%">
        <el-table-column prop="configCode" label="规则编码" min-width="180" />
        <el-table-column prop="configName" label="规则名称" min-width="160" />
        <el-table-column label="适用范围" width="100"><template #default="{ row }">{{ scopeName(row.configScopeType) }}</template></el-table-column>
        <el-table-column prop="configValue" label="规则配置" min-width="240" />
        <el-table-column prop="versionNo" label="版本" width="80" />
        <el-table-column label="启用" width="90">
          <template #default="{ row }"><el-switch :model-value="row.status === 1" disabled /></template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BIcon } from '@/components/common';
import { pageSystemConfigs, type SystemConfigDTO } from '@/api/management';

const riskRules = ref<SystemConfigDTO[]>([]); const loading = ref(false);
function scopeName(value: number) { return ({ 1: '全局', 2: '城市', 3: '仓库', 4: '供应商' } as Record<number, string>)[value] || '-'; }
async function load() {
    loading.value = true;
    try {
        riskRules.value = (await pageSystemConfigs({ pageNum: 1, pageSize: 200, codePrefix: 'risk.' })).list;
    } catch {
        riskRules.value = [];
        ElMessage.error('风控规则加载失败');
    } finally { loading.value = false; }
}
onMounted(load);
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
