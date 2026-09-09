<template>
  <section>
    <h1 class="page-title">上架作业</h1>
    <div class="panel">
      <div class="phead"><b>上架任务</b><span class="cnt">共 {{ putawayRows.length }} 项；上架需绑定目标库区库位，完成后更新库存</span></div>
      <el-table :data="putawayRows" style="width: 100%">
        <el-table-column prop="putawayNo" label="上架单号" width="160" />
        <el-table-column prop="inboundNo" label="来源入库单" width="160" />
        <el-table-column prop="skuName" label="商品" min-width="150" />
        <el-table-column label="数量" width="90"><template #default="{ row }"><span class="mono">{{ row.qty }}</span></template></el-table-column>
        <el-table-column prop="fromZone" label="来源库区" width="110" />
        <el-table-column label="目标库位" width="180">
          <template #default="{ row }">
            <span v-if="row.targetLocation">{{ row.targetZone }} / {{ row.targetLocation }}</span>
            <span v-else class="unbound">待分配</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="putawayStatusMap[row.status].text" :type="putawayStatusMap[row.status].type" /></template></el-table-column>
      </el-table>
    </div>

  </section>
</template>

<script setup lang="ts">
import { BTag } from '@/components/common';
import { putawayRows, putawayStatusMap } from '@/data/wms';
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.unbound { color: var(--b1-warn); font-weight: 600; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.lnk:hover { text-decoration: underline; }
</style>
