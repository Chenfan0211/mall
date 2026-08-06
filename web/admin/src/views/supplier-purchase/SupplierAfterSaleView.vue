<template>
  <section>
    <h1 class="page-title">供应商售后</h1>
    <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 16px"
      title="示例数据：供应商售后接口（mall-supplier / mall-aftersale）暂未提供，页面为演示态，接口就绪后接入。" />
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="售后单号/供应商" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px">
          <el-option v-for="(v, k) in supAfsStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>供应商售后单</b><span class="cnt">共 {{ rows.length }} 单</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="afsNo" label="售后单号" width="160" />
        <el-table-column prop="supplier" label="供应商" width="110" />
        <el-table-column prop="product" label="商品" width="130" />
        <el-table-column prop="type" label="类型" width="110" />
        <el-table-column prop="duty" label="责任方" width="90" />
        <el-table-column label="退回量" width="80"><template #default="{ row }"><span class="mono">{{ row.returnQty }}</span></template></el-table-column>
        <el-table-column label="索赔额" width="100"><template #default="{ row }"><span class="mono">¥{{ row.claimAmount }}</span></template></el-table-column>
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="supAfsStatusMap[row.status].text" :type="supAfsStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'pending'" class="lnk" @click="act(row, '确认退供')">确认退供</span>
            <span v-if="row.status === 'confirmed'" class="lnk" @click="act(row, '生成索赔')">生成索赔</span>
            <span class="lnk" @click="act(row, '查看详情')">详情</span>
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
import { supAfterSales, supAfsStatusMap, type SupAfterSaleRow } from '@/mock/supplier';

const kw = ref(''); const status = ref('');
const rows = computed(() => supAfterSales.filter((a) =>
    (!kw.value || a.afsNo.includes(kw.value) || a.supplier.includes(kw.value)) &&
    (!status.value || a.status === status.value)));

function reset() { kw.value = status.value = ''; }
function act(row: SupAfterSaleRow, label: string) { ElMessage.success(`${label}：${row.afsNo}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
