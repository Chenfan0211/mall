<template>
  <section>
    <div class="head">
      <h1 class="page-title">供应商结算</h1>
      <el-button type="primary" @click="msg('导出结算单')"><BIcon name="Download" :size="16" /> 导出</el-button>
    </div>
    <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 16px"
      title="示例数据：供应商结算接口（fin_supplier_settlement 对应查询）暂未开放，页面为演示态，接口就绪后接入。" />

    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="结算单号/供应商" clearable style="width: 220px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in settleStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>结算单</b><span class="cnt">共 {{ rows.length }} 单</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="detail">
              <div class="detail__i"><span>入库金额</span><b class="mono">¥{{ row.inAmount }}</b></div>
              <div class="detail__i deduct"><span>扣点</span><b class="mono">-¥{{ row.rebateDeduct }}</b></div>
              <div class="detail__i deduct"><span>缺货扣减</span><b class="mono">-¥{{ row.shortageDeduct }}</b></div>
              <div class="detail__i deduct"><span>售后扣回</span><b class="mono">-¥{{ row.afsDeduct }}</b></div>
              <div class="detail__i deduct"><span>索赔扣除</span><b class="mono">-¥{{ row.claimDeduct }}</b></div>
              <div class="detail__i final"><span>实结金额</span><b class="mono">¥{{ row.finalAmount }}</b></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="settleNo" label="结算单号" width="170" />
        <el-table-column prop="supplier" label="供应商" width="120" />
        <el-table-column prop="period" label="结算周期" width="110" />
        <el-table-column label="入库金额" width="130"><template #default="{ row }"><span class="mono">¥{{ row.inAmount }}</span></template></el-table-column>
        <el-table-column label="实结金额" width="130"><template #default="{ row }"><span class="mono strong">¥{{ row.finalAmount }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="settleStatusMap[row.status].text" :type="settleStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'wait'" class="lnk" @click="confirm(row)">确认结算</span>
            <span class="lnk" @click="msg('查看明细')">明细</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { settlements, settleStatusMap, type SettlementRow } from '@/mock/supplier';

const kw = ref(''); const status = ref('');
const rows = computed(() => settlements.filter((s) =>
    (!kw.value || s.settleNo.includes(kw.value) || s.supplier.includes(kw.value)) &&
    (!status.value || s.status === status.value)));

function reset() { kw.value = status.value = ''; }
function confirm(row: SettlementRow) {
    ElMessageBox.confirm(`确认结算「${row.settleNo}」实结金额 ¥${row.finalAmount}？`, '结算确认', { type: 'warning' })
        .then(() => ElMessage.success('已确认结算（示例）')).catch(() => {});
}
function msg(label: string) { ElMessage.success(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.detail { display: flex; flex-wrap: wrap; gap: 12px; padding: 16px 40px; }
.detail__i { display: flex; flex-direction: column; gap: 5px; padding: 12px 18px; min-width: 130px; background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 10px; span { font-size: 12px; color: var(--b1-muted); } b { font-size: 15px; } }
.detail__i.deduct b { color: var(--b1-danger); }
.detail__i.final { background: var(--b1-pri-soft); border-color: var(--b1-pri); b { color: var(--b1-pri); } }
</style>
