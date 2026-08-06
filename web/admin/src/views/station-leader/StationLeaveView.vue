<template>
  <section>
    <h1 class="page-title">休假管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="休假单号/自提点" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in leaveStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>休假申请</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="leaveNo" label="休假单号" width="160" />
        <el-table-column prop="station" label="自提点" width="140" />
        <el-table-column prop="dateRange" label="休假时段" width="180" />
        <el-table-column prop="reason" label="原因" min-width="140" />
        <el-table-column label="受影响订单" width="120">
          <template #default="{ row }"><span class="mono" :class="{ warn: row.affectedOrders > 0 }">{{ row.affectedOrders }}</span> 单</template>
        </el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="leaveStatusMap[row.status].text" :type="leaveStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'pending'">
              <span class="lnk" @click="act(row, '批准')">批准</span>
              <span class="lnk lnk--danger" @click="act(row, '驳回')">驳回</span>
            </template>
            <span v-if="row.affectedOrders > 0" class="lnk" @click="viewOrders(row)">受影响订单</span>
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
import { leaves, leaveStatusMap, type LeaveRow } from '@/mock/station';

const kw = ref(''); const status = ref('');
const rows = computed(() => leaves.filter((l) =>
    (!kw.value || l.leaveNo.includes(kw.value) || l.station.includes(kw.value)) &&
    (!status.value || l.status === status.value)));

function reset() { kw.value = status.value = ''; }
function act(row: LeaveRow, label: string) {
    const tip = row.affectedOrders > 0 ? `，${row.affectedOrders} 单需转移/退款处理` : '';
    ElMessage.success(`${label}休假申请 ${row.leaveNo}${tip}（示例）`);
}
function viewOrders(row: LeaveRow) { ElMessage.info(`查看「${row.station}」休假期 ${row.affectedOrders} 单受影响订单（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.warn { color: var(--b1-danger); font-weight: 600; }
</style>
