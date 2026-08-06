<template>
  <section>
    <h1 class="page-title">签收到店追踪</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="自提点/司机" clearable style="width: 200px" />
        <el-select v-model="onlyException" placeholder="全部" clearable style="width: 140px">
          <el-option label="仅看异常" :value="true" />
          <el-option label="仅看正常" :value="false" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>签到记录</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="signNo" label="签到单号" width="160" />
        <el-table-column prop="station" label="自提点" width="140" />
        <el-table-column prop="driver" label="司机" width="130" />
        <el-table-column prop="signTime" label="签到时间" width="130" />
        <el-table-column label="订单件数" width="100"><template #default="{ row }"><span class="mono">{{ row.orderCount }}</span></template></el-table-column>
        <el-table-column label="异常" min-width="160">
          <template #default="{ row }">
            <span v-if="row.hasException" class="ex"><BIcon name="TriangleAlert" :size="14" /> {{ row.exceptionNote }}</span>
            <span v-else class="ok"><BIcon name="CircleCheck" :size="14" /> 正常签收</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="msg('订单明细', row)">订单明细</span>
            <span v-if="row.hasException" class="lnk lnk--danger" @click="msg('异常处理', row)">异常处理</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BIcon } from '@/components/common';
import { signs, type SignRow } from '@/mock/station';

const kw = ref(''); const onlyException = ref<boolean | ''>('');
const rows = computed(() => signs.filter((s) =>
    (!kw.value || s.station.includes(kw.value) || s.driver.includes(kw.value)) &&
    (onlyException.value === '' || s.hasException === onlyException.value)));

function reset() { kw.value = ''; onlyException.value = ''; }
function msg(label: string, row: SignRow) { ElMessage.success(`${label}：${row.signNo}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.ex { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: var(--b1-danger); }
.ok { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: var(--b1-ok); }
</style>
