<template>
  <section>
    <div class="head">
      <h1 class="page-title">城市排行</h1>
      <div class="act">
        <el-select v-model="metric" style="width: 150px">
          <el-option label="按 GMV" value="gmv" />
          <el-option label="按订单数" value="orders" />
          <el-option label="按履约率" value="fulfill" />
        </el-select>
        <el-date-picker v-model="range" type="daterange" range-separator="至" start-placeholder="开始" end-placeholder="结束" style="width: 260px" />
      </div>
    </div>
    <div class="panel">
      <div class="phead"><b><BIcon name="Trophy" :size="18" /> 城市表现排名</b><span class="cnt">近 7 日 · 数据示例</span></div>
      <el-table :data="cityRank" style="width: 100%">
        <el-table-column label="排名" width="90">
          <template #default="{ row }">
            <span class="rank" :class="{ 'rank--top': row.rank <= 3 }">{{ row.rank }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="city" label="城市" width="120" />
        <el-table-column prop="gmv" label="GMV" width="130" />
        <el-table-column prop="orders" label="订单数" width="110" />
        <el-table-column prop="refundRate" label="退款率" width="100" />
        <el-table-column prop="shortageRate" label="缺货率" width="100" />
        <el-table-column label="履约率" min-width="200">
          <template #default="{ row }">
            <BProgress :pct="row.fulfillRate" :color="row.fulfillRate >= 96 ? 'ok' : row.fulfillRate >= 93 ? 'warn' : 'danger'" />
          </template>
        </el-table-column>
        <el-table-column label="排名变化" width="110">
          <template #default="{ row }">
            <span v-if="row.move > 0" class="move up"><BIcon name="ArrowUp" :size="13" />{{ row.move }}</span>
            <span v-else-if="row.move < 0" class="move down"><BIcon name="ArrowDown" :size="13" />{{ -row.move }}</span>
            <span v-else class="move flat">—</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { BIcon, BProgress } from '@/components/common';
import { cityRank } from '@/mock/operation';

const metric = ref('gmv');
const range = ref();
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .act { display: flex; gap: 10px; margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { margin-left: auto; font-size: 12px; color: var(--b1-muted); } }
.rank { display: inline-grid; place-items: center; width: 26px; height: 26px; font-size: 13px; font-weight: 700; color: var(--b1-muted); }
.rank--top { color: #fff; background: var(--b1-brand-grad); border-radius: 8px; }
.move { display: inline-flex; align-items: center; gap: 2px; font-size: 13px; font-weight: 600; }
.move.up { color: var(--b1-ok); }
.move.down { color: var(--b1-danger); }
.move.flat { color: var(--b1-muted); }
</style>
