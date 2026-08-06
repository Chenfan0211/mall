<template>
  <section>
    <h1 class="page-title">异常资金</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="异常单号/相关方" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in riskFundStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>异常资金清单</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="fundNo" label="异常单号" width="160" />
        <el-table-column prop="type" label="异常类型" width="110" />
        <el-table-column prop="party" label="相关方" width="120" />
        <el-table-column label="异常金额" width="120"><template #default="{ row }"><span class="mono strong danger">¥{{ row.amount }}</span></template></el-table-column>
        <el-table-column prop="reason" label="异常原因" min-width="150" />
        <el-table-column prop="foundTime" label="发现时间" width="130" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="riskFundStatusMap[row.status].text" :type="riskFundStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status !== 'closed'">
              <span class="lnk" @click="act(row, '重试')">重试</span>
              <span class="lnk" @click="act(row, '手工调整')">手工调整</span>
              <span class="lnk lnk--danger" @click="act(row, '关闭')">关闭</span>
            </template>
            <span v-else class="lnk" @click="act(row, '查看')">查看</span>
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
import { riskFunds, riskFundStatusMap, type RiskFundRow } from '@/mock/finance';

const kw = ref(''); const status = ref('');
const rows = computed(() => riskFunds.filter((r) =>
    (!kw.value || r.fundNo.includes(kw.value) || r.party.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
function act(row: RiskFundRow, label: string) { ElMessage.success(`${label}：${row.fundNo}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.danger { color: var(--b1-danger); }
</style>
