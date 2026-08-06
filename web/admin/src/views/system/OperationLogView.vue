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
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>操作留痕</b><span class="cnt">共 {{ rows.length }} 条；高风险动作（发布/下架/退款/分账/提现/库存/导出）标红</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="time" label="时间" width="170" />
        <el-table-column prop="operator" label="操作人" width="110" />
        <el-table-column prop="module" label="模块" width="130" />
        <el-table-column label="动作" width="130">
          <template #default="{ row }">
            <span :class="{ risk: row.highRisk }">{{ row.action }}</span>
            <BIcon v-if="row.highRisk" name="ShieldAlert" :size="13" class="rk" />
          </template>
        </el-table-column>
        <el-table-column prop="target" label="操作对象" min-width="220" />
        <el-table-column prop="ip" label="IP" width="120"><template #default="{ row }"><span class="code">{{ row.ip }}</span></template></el-table-column>
        <el-table-column label="操作" width="90" fixed="right"><template #default="{ row }"><span class="lnk" @click="detail(row)">详情</span></template></el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BIcon } from '@/components/common';
import { logs, type LogRow } from '@/mock/system';

const kw = ref(''); const mod = ref(''); const onlyRisk = ref(false);
const modules = [...new Set(logs.map((l) => l.module))];
const rows = computed(() => logs.filter((l) =>
    (!kw.value || l.operator.includes(kw.value) || l.target.includes(kw.value)) &&
    (!mod.value || l.module === mod.value) &&
    (!onlyRisk.value || l.highRisk)));

function reset() { kw.value = mod.value = ''; onlyRisk.value = false; }
function detail(row: LogRow) { ElMessage.info(`日志详情：${row.operator} · ${row.action}（示例）`); }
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
