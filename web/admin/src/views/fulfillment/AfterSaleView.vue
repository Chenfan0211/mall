<template>
  <section>
    <h1 class="page-title">售后中心</h1>
    <div class="cards">
      <BKpiCard label="待审核" :value="counts.pending" delta="<span>需处理</span>" icon="ClipboardCheck" color="warn" variant="b" />
      <BKpiCard label="待退款" :value="counts.waitRefund" delta="<span>处理中</span>" icon="Loader" color="pri" variant="b" />
      <BKpiCard label="退款失败" :value="counts.failed" delta="<span>需重试</span>" icon="CircleAlert" color="danger" variant="b" />
      <BKpiCard label="退款成功" :value="counts.success" delta="<span>已完成</span>" icon="CircleCheck" color="ok" variant="b" />
    </div>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="售后单号/订单号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.afterSaleType" placeholder="售后类型" clearable style="width: 130px">
          <el-option v-for="(v, k) in typeMap" :key="k" :label="v" :value="Number(k)" />
        </el-select>
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>售后单列表</b><span class="cnt">共 {{ total }} 单</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="afterSaleNo" label="售后单号" width="180" />
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column label="用户" width="90"><template #default="{ row }">{{ row.userId }}</template></el-table-column>
        <el-table-column label="城市" width="80"><template #default="{ row }">{{ cityName(row.cityId) }}</template></el-table-column>
        <el-table-column label="类型" width="100"><template #default="{ row }"><BTag :text="typeMap[row.afterSaleType] || String(row.afterSaleType)" type="pri" /></template></el-table-column>
        <el-table-column prop="applyReason" label="申请原因" min-width="150" show-overflow-tooltip />
        <el-table-column label="退款额" width="100"><template #default="{ row }"><span class="mono">¥{{ money(row.refundAmount) }}</span></template></el-table-column>
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 10" v-perm="'aftersale:audit'" class="lnk" @click="audit(row, '通过')">通过</span>
            <span v-if="row.status === 10" v-perm="'aftersale:audit'" class="lnk lnk--danger" @click="audit(row, '驳回')">驳回</span>
            <span v-if="row.status === 50" v-perm="'aftersale:refund'" class="lnk lnk--danger" @click="retry(row)">重试退款</span>
            <span v-if="row.status !== 10 && row.status !== 50" class="none">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          layout="prev, pager, next, total"
          :total="total"
          :page-size="query.pageSize"
          :current-page="query.pageNum"
          @current-change="onPage"
        />
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { ElMessageBox } from 'element-plus/es/components/message-box/index.mjs';
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag, BKpiCard } from '@/components/common';
import { approveAfterSale, pageAfterSales, rejectAfterSale, type AfterSaleDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<AfterSaleDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; afterSaleType?: number; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const counts = reactive({ pending: 0, waitRefund: 0, failed: 0, success: 0 });

// after_sale_type 1仅退款 2退货退款
const typeMap: Record<number, string> = { 1: '仅退款', 2: '退货退款' };
// after_sale_status 10待审核 20已审核待退货 30已审核待退款 40退款成功 50退款失败 60已驳回 70已撤销
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' },
    20: { text: '待退货', type: 'pri' },
    30: { text: '待退款', type: 'pri' },
    40: { text: '退款成功', type: 'ok' },
    50: { text: '退款失败', type: 'danger' },
    60: { text: '已驳回', type: 'danger' },
    70: { text: '已撤销', type: 'pri' }
};
const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }
function money(v?: string) { return v == null ? '0.00' : Number(v).toFixed(2); }

async function load() {
    loading.value = true;
    try {
        const res = await pageAfterSales({ ...query, keyword: filter.keyword, afterSaleType: filter.afterSaleType, status: filter.status });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('售后列表加载失败');
    } finally {
        loading.value = false;
    }
}
// KPI 取各状态真实总数（非当前页统计），逐状态查 total
async function loadCounts() {
    try {
        const [p, w, f, s] = await Promise.all([
            pageAfterSales({ pageNum: 1, pageSize: 1, status: 10 }),
            pageAfterSales({ pageNum: 1, pageSize: 1, status: 30 }),
            pageAfterSales({ pageNum: 1, pageSize: 1, status: 50 }),
            pageAfterSales({ pageNum: 1, pageSize: 1, status: 40 })
        ]);
        counts.pending = p.total; counts.waitRefund = w.total; counts.failed = f.total; counts.success = s.total;
    } catch { /* KPI 失败不阻断列表 */ }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.afterSaleType = filter.status = undefined; query.pageNum = 1; load(); }

async function audit(row: AfterSaleDTO, label: string) {
    const action = label === '通过' ? approveAfterSale : rejectAfterSale;
    try {
        await ElMessageBox.confirm(`确认${label}售后单「${row.afterSaleNo}」？`, `售后${label}`, { type: 'warning' });
        await action(row.id);
        ElMessage.success(`${label}成功`);
        await load();
        await loadCounts();
    } catch {
        // 用户取消或请求失败都不额外提示，交给已有消息层处理
    }
}
function retry(row: AfterSaleDTO) {
    ElMessageBox.confirm(`确认对「${row.afterSaleNo}」重新发起退款？`, '重试退款', { type: 'warning' })
        .then(() => ElMessage.info('重试退款待接 /aftersale/after-sales/{id}/refund 接口')).catch(() => {});
}
onMounted(() => { load(); loadCounts(); });
</script>

<style scoped lang="scss">
.cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.none { color: var(--b1-muted); }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
@media (max-width: 1180px) { .cards { grid-template-columns: repeat(2, 1fr); } }
</style>
