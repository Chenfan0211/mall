<template>
  <section>
    <h1 class="page-title">回仓处理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="回仓单 / 配送单 / 自提点" clearable style="width: 240px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 150px">
          <el-option v-for="(v, k) in returnStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>回仓单</b><span class="cnt">自提点拒收 / 异常退回，须主管确认后方可回仓入库并生成流水</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="returnNo" label="回仓单号" width="160" />
        <el-table-column prop="deliveryNo" label="来源配送单" width="160" />
        <el-table-column prop="station" label="自提点" width="150" />
        <el-table-column prop="skuName" label="商品" min-width="150" />
        <el-table-column label="退货数" width="90"><template #default="{ row }"><span class="mono">{{ row.returnQty }}</span></template></el-table-column>
        <el-table-column prop="reason" label="原因" width="150" />
        <el-table-column prop="driver" label="司机" width="90" />
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="returnStatusMap[row.status].text" :type="returnStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'wait_confirm'" class="lnk" @click="confirm(row)">主管确认回仓</span>
            <span v-else class="muted">已处理</span>
            <span class="lnk" @click="msg('明细 ' + row.returnNo)">明细</span>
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
import { returnRows, returnStatusMap, type ReturnRow } from '@/mock/wms';

const kw = ref(''); const status = ref('');
const rows = computed(() => returnRows.filter((r) =>
    (!kw.value || r.returnNo.includes(kw.value) || r.deliveryNo.includes(kw.value) || r.station.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

function reset() { kw.value = status.value = ''; }
function confirm(row: ReturnRow) {
    ElMessageBox.confirm(`确认「${row.returnNo}」回仓入库？${row.skuName} × ${row.returnQty}，将按批次回补库存并生成入库流水、记操作日志。`, '主管确认回仓', { type: 'warning' })
        .then(() => ElMessage.success('已确认回仓入库（示例，留痕）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.lnk:hover { text-decoration: underline; }
</style>
