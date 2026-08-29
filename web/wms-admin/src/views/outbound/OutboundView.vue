<template>
  <section>
    <h1 class="page-title">出库单据</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="出库单号 / 装车单 / 线路" clearable style="width: 240px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in outboundStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>出库单</b><span class="cnt">来源装车单；出库须已装车发车，且同一装车单不可重复出库</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="outboundNo" label="出库单号" width="170" />
        <el-table-column prop="loadingNo" label="来源装车单" width="160" />
        <el-table-column prop="line" label="配送线路" width="120" />
        <el-table-column label="出库数" width="100"><template #default="{ row }"><span class="mono">{{ row.outboundQty ?? 0 }}</span></template></el-table-column>
        <el-table-column prop="outboundTime" label="出库时间" width="130" />
        <el-table-column prop="operator" label="操作人" width="100" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="outboundStatusMap[row.status].text" :type="outboundStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
          <el-button v-if="row.status === 'wait'" link type="primary" @click="doOutbound(row)">确认出库</el-button>
            <span v-else class="muted">已出库</span>
            <span class="lnk" @click="openDetail(row)">明细</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 出库单明细抽屉 -->
    <el-drawer v-model="drawer" :title="cur ? cur.outboundNo + ' 明细' : ''" size="480px">
      <template v-if="cur">
        <div class="d-meta">
          <div><span>来源装车单</span><b>{{ cur.loadingNo }}</b></div>
          <div><span>配送线路</span><b>{{ cur.line }}</b></div>
          <div><span>状态</span><BTag :text="outboundStatusMap[cur.status].text" :type="outboundStatusMap[cur.status].type" /></div>
        </div>
        <div class="d-title">出库商品明细</div>
        <el-table :data="items" size="small">
          <el-table-column prop="skuName" label="商品" min-width="150" />
          <el-table-column prop="batchNo" label="批次" width="130" />
          <el-table-column label="数量" width="80"><template #default="{ row }"><span class="mono">{{ row.qty }}</span></template></el-table-column>
        </el-table>
        <div class="d-note"><BIcon name="Info" :size="14" /> 出库将扣减对应批次库存并生成库存流水，可在库存流水页按出库单号追溯。</div>
      </template>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { ElMessageBox } from 'element-plus/es/components/message-box/index.mjs';
import { computed, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { outboundRows, outboundStatusMap, outboundItems, type OutboundRow } from '@/data/wms';
import { confirmOutbound } from '@/api/wms';
import { useSessionStore } from '@/store/session';

const kw = ref(''); const status = ref('');
const session = useSessionStore();
const rows = computed(() => outboundRows.filter((r) =>
    (!kw.value || r.outboundNo.includes(kw.value) || r.loadingNo.includes(kw.value) || r.line.includes(kw.value)) &&
    (!status.value || r.status === status.value)));

const drawer = ref(false);
const cur = ref<OutboundRow | null>(null);
const items = computed(() => (cur.value ? outboundItems[cur.value.outboundNo] ?? [] : []));

function reset() { kw.value = status.value = ''; }
function openDetail(row: OutboundRow) { cur.value = row; drawer.value = true; }
function doOutbound(row: OutboundRow) {
    if (row.status === 'done') { ElMessage.warning('该装车单已出库，不可重复出库'); return; }
    ElMessageBox.confirm(`确认「${row.outboundNo}」出库？须确认对应装车单已装车发车，出库后扣减库存并生成流水，不可重复出库。`, '确认出库', { type: 'warning' })
        .then(async () => {
            await confirmOutbound(row.id, { accountId: session.accountId, idempotentKey: `wms-outbound-${row.id}-${Date.now()}` });
            ElMessage.success('出库已确认');
            window.location.reload();
        }).catch(() => {});
}
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.muted { margin-right: 12px; font-size: 13px; color: var(--b1-muted); }
.d-meta { display: flex; flex-direction: column; gap: 10px; padding: 4px 2px 16px; div { display: flex; justify-content: space-between; align-items: center; span { font-size: 13px; color: var(--b1-muted); } b { font-size: 13.5px; } } }
.d-title { padding: 12px 0 10px; font-size: 14px; font-weight: 650; border-top: 1px solid var(--b1-bd); }
.d-note { display: flex; align-items: center; gap: 6px; margin-top: 14px; padding: 10px 12px; font-size: 12.5px; color: var(--b1-muted); background: var(--b1-panel2); border-radius: 10px; }
</style>
