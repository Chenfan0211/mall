<template>
  <section>
    <div class="head">
      <h1 class="page-title">风控规则</h1>
      <el-button type="primary" @click="msg('新增规则')"><BIcon name="Plus" :size="16" /> 新增规则</el-button>
    </div>
    <div class="panel">
      <div class="phead"><b><BIcon name="ShieldCheck" :size="18" /> 资金与风控规则</b><span class="cnt">阈值与动作配置</span></div>
      <el-table :data="riskRules" style="width: 100%">
        <el-table-column prop="ruleCode" label="规则编码" width="120" />
        <el-table-column prop="name" label="规则名称" min-width="160" />
        <el-table-column prop="scope" label="适用范围" width="100" />
        <el-table-column prop="threshold" label="阈值" width="140" />
        <el-table-column prop="action" label="触发动作" min-width="200" />
        <el-table-column label="启用" width="90">
          <template #default="{ row }"><el-switch v-model="row.enabled" @change="toggle(row)" /></template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }"><span class="lnk" @click="msg('编辑 ' + row.name)">编辑</span></template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { BIcon } from '@/components/common';
import { riskRules, type RiskRuleRow } from '@/mock/finance';

function toggle(row: RiskRuleRow) { ElMessage.success(`规则「${row.name}」已${row.enabled ? '启用' : '停用'}（示例）`); }
function msg(label: string) { ElMessage.success(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
