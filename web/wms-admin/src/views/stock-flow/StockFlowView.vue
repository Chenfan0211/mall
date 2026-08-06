<template>
  <section>
    <h1 class="page-title">库存流水</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="流水号 / 商品 / 来源单" clearable style="width: 240px" />
        <el-select v-model="type" placeholder="全部类型" clearable style="width: 130px">
          <el-option v-for="t in typeList" :key="t" :label="t" :value="t" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>库存流水</b><span class="cnt">共 {{ rows.length }} 条；所有库存变动可追溯，只读不可改</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="logNo" label="流水号" width="170" />
        <el-table-column prop="time" label="时间" width="130" />
        <el-table-column prop="skuName" label="商品" min-width="150" />
        <el-table-column label="类型" width="90"><template #default="{ row }"><BTag :text="row.changeType" :type="flowTone(row.changeType)" /></template></el-table-column>
        <el-table-column label="变动前" width="90"><template #default="{ row }"><span class="mono">{{ row.before }}</span></template></el-table-column>
        <el-table-column label="变动" width="90"><template #default="{ row }"><span class="mono" :class="row.change >= 0 ? 'up' : 'down'">{{ row.change > 0 ? '+' : '' }}{{ row.change }}</span></template></el-table-column>
        <el-table-column label="变动后" width="90"><template #default="{ row }"><span class="mono">{{ row.after }}</span></template></el-table-column>
        <el-table-column prop="bizNo" label="来源单号" width="160" />
        <el-table-column prop="operator" label="操作人" width="110" />
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { stockFlowRows } from '@/mock/wms';

const kw = ref(''); const type = ref('');
const typeList = [...new Set(stockFlowRows.map((r) => r.changeType))];
const rows = computed(() => stockFlowRows.filter((r) =>
    (!kw.value || r.logNo.includes(kw.value) || r.skuName.includes(kw.value) || r.bizNo.includes(kw.value)) &&
    (!type.value || r.changeType === type.value)));

function flowTone(t: string): 'pri' | 'ok' | 'warn' | 'danger' {
    if (t === '入库') return 'ok';
    if (t === '出库') return 'danger';
    if (t === '锁定') return 'warn';
    return 'pri';
}
function reset() { kw.value = type.value = ''; }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.up { color: var(--b1-ok); font-weight: 650; }
.down { color: var(--b1-danger); font-weight: 650; }
</style>
