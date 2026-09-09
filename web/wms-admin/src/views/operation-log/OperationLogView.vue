<template>
  <section>
    <h1 class="page-title">操作日志</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="操作人 / 模块 / 单号" clearable style="width: 240px" />
        <el-select v-model="module" placeholder="全部模块" clearable style="width: 150px">
          <el-option v-for="m in moduleList" :key="m" :label="m" :value="m" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>仓储操作日志</b><span class="cnt">收货 / 出库 / 库存调整 / 发车等关键动作均留痕，可追溯不可改</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="time" label="时间" width="160" />
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column prop="role" label="角色" width="110" />
        <el-table-column prop="module" label="模块" width="120" />
        <el-table-column label="动作" min-width="140">
          <template #default="{ row }">
            <span :class="{ hi: isKey(row.action) }">
              <BIcon v-if="isKey(row.action)" name="ShieldAlert" :size="13" /> {{ row.action }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="bizNo" label="业务单号" width="170" />
        <el-table-column label="结果" width="90"><template #default="{ row }"><BTag :text="logResultMap[row.result].text" :type="logResultMap[row.result].type" /></template></el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { wmsLogs, logResultMap } from '@/data/wms';

const KEY_ACTIONS = ['出库', '发车', '差异', '冻结', '调整', '回仓'];
const kw = ref(''); const module = ref('');
const moduleList = [...new Set(wmsLogs.map((r) => r.module))];
const rows = computed(() => wmsLogs.filter((r) =>
    (!kw.value || r.operator.includes(kw.value) || r.module.includes(kw.value) || r.bizNo.includes(kw.value)) &&
    (!module.value || r.module === module.value)));

function isKey(action: string) { return KEY_ACTIONS.some((k) => action.includes(k)); }
function reset() { kw.value = module.value = ''; }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.hi { display: inline-flex; align-items: center; gap: 4px; color: var(--b1-danger); font-weight: 600; }
</style>
