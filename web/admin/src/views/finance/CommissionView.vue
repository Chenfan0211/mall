<template>
  <section>
    <h1 class="page-title">分佣中心</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="分佣单号/订单号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.subjectType" placeholder="分佣对象" clearable style="width: 130px">
          <el-option v-for="(v, k) in subjectMap" :key="k" :label="v" :value="Number(k)" />
        </el-select>
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 120px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>分佣明细</b><span class="cnt">按订单商品维度 · 共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="commissionNo" label="分佣单号" width="200" />
        <el-table-column label="订单号" width="120"><template #default="{ row }">{{ row.orderId }}</template></el-table-column>
        <el-table-column label="订单商品" width="120"><template #default="{ row }">{{ row.orderItemId || '—' }}</template></el-table-column>
        <el-table-column label="分佣对象" min-width="150">
          <template #default="{ row }">
            <span class="tp">{{ subjectMap[row.subjectType] || '类型' + row.subjectType }}</span>
            <span class="sid">{{ row.subjectId ?? '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="分佣金额" width="120"><template #default="{ row }"><span class="mono strong">¥{{ fmtAmt(row.commissionAmount) }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="记录时间" width="140"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }"><span class="lnk" @click="openDetail(row)">明细</span></template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" />
      </div>
    </div>

    <el-drawer v-model="drawerVisible" :title="current?.commissionNo" size="480px">
      <div v-if="current">
        <dl class="kv">
          <div><dt>订单号</dt><dd>{{ current.orderId }}</dd></div>
          <div><dt>订单商品</dt><dd>{{ current.orderItemId || '—' }}</dd></div>
          <div><dt>分佣对象</dt><dd>{{ subjectMap[current.subjectType] || '类型' + current.subjectType }} · {{ current.subjectId ?? '—' }}</dd></div>
          <div><dt>供应商</dt><dd>{{ current.supplierId ?? '—' }}</dd></div>
          <div><dt>自提点</dt><dd>{{ current.stationId ?? '—' }}</dd></div>
          <div><dt>分佣金额</dt><dd class="mono strong">¥{{ fmtAmt(current.commissionAmount) }}</dd></div>
          <div><dt>状态</dt><dd><BTag :text="statusMap[current.status]?.text || String(current.status)" :type="statusMap[current.status]?.type || 'pri'" /></dd></div>
          <div v-if="current.createTime"><dt>记录时间</dt><dd>{{ fmt(current.createTime) }}</dd></div>
        </dl>
        <el-alert type="info" :closable="false" show-icon title="关联分账流水与扣回明细需分账流水接口（待接 /finance/split*，当前未就绪）" />
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageCommissions, type CommissionDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<CommissionDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; subjectType?: number; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<CommissionDTO>();

// fin_commission_detail.subject_type 1自提点 2团长 3供应商 4平台
const subjectMap: Record<number, string> = { 1: '自提点', 2: '团长', 3: '供应商', 4: '平台' };
// fin_commission_detail.status 10待计算 20待分账 30已分账 40已扣回
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待计算', type: 'warn' },
    20: { text: '待分账', type: 'pri' },
    30: { text: '已分账', type: 'ok' },
    40: { text: '已扣回', type: 'danger' }
};
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }
function fmtAmt(a?: string | number) { return a === undefined || a === null ? '0.00' : Number(a).toFixed(2); }

async function load() {
    loading.value = true;
    try {
        const res = await pageCommissions({ ...query, keyword: filter.keyword, subjectType: filter.subjectType, status: filter.status });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('分佣明细加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.subjectType = undefined; filter.status = undefined; query.pageNum = 1; load(); }
function openDetail(row: CommissionDTO) { current.value = row; drawerVisible.value = true; }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.tp { padding: 1px 7px; font-size: 11px; color: var(--b1-muted); background: var(--b1-panel2); border-radius: 6px; }
.sid { margin-left: 8px; font-size: 13px; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
.kv { margin: 0 0 20px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
</style>
