<template>
  <section>
    <h1 class="page-title">订单中心</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="订单号/提货人/手机号" clearable style="width: 210px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.tradeStatus" placeholder="交易状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in tradeMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-select v-model="filter.fulfillStatus" placeholder="履约状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in fulfillMap" :key="k" :label="v" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>订单列表</b><span class="cnt">共 {{ total }} 单</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="orderNo" label="订单号" width="200" />
        <el-table-column label="城市" width="80"><template #default="{ row }">{{ cityName(row.cityId) }}</template></el-table-column>
        <el-table-column label="提货人" min-width="150">
          <template #default="{ row }">
            <span>{{ row.pickupName || '—' }}</span>
            <span v-if="row.pickupMobile" class="mobile">（{{ row.pickupMobile }}）</span>
          </template>
        </el-table-column>
        <el-table-column label="自提点" width="90"><template #default="{ row }">{{ row.stationId ?? '—' }}</template></el-table-column>
        <el-table-column label="实付" width="100"><template #default="{ row }"><span class="mono strong">¥{{ money(row.payAmount) }}</span></template></el-table-column>
        <el-table-column label="交易" width="90"><template #default="{ row }"><BTag :text="tradeMap[row.tradeStatus]?.text || row.tradeStatus" :type="tradeMap[row.tradeStatus]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="支付" width="100"><template #default="{ row }"><BTag :text="payMap[row.payStatus] || String(row.payStatus)" :type="payType(row.payStatus)" /></template></el-table-column>
        <el-table-column label="履约" width="90"><template #default="{ row }">{{ fulfillMap[row.fulfillStatus] || row.fulfillStatus }}</template></el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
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

    <el-drawer v-model="drawerVisible" :title="current?.orderNo" size="560px">
      <div v-if="current" class="od">
        <dl class="kv">
          <div><dt>城市</dt><dd>{{ cityName(current.cityId) }}</dd></div>
          <div><dt>自提点</dt><dd>{{ current.stationId ?? '—' }}</dd></div>
          <div><dt>团长</dt><dd>{{ current.leaderId ?? '—' }}</dd></div>
          <div><dt>提货人</dt><dd>{{ current.pickupName || '—' }}<span v-if="current.pickupMobile">（{{ current.pickupMobile }}）</span></dd></div>
          <div><dt>订单金额</dt><dd class="mono">¥{{ money(current.totalAmount) }}</dd></div>
          <div><dt>实付金额</dt><dd class="mono strong">¥{{ money(current.payAmount) }}</dd></div>
          <div><dt>交易状态</dt><dd><BTag :text="tradeMap[current.tradeStatus]?.text || String(current.tradeStatus)" :type="tradeMap[current.tradeStatus]?.type || 'pri'" /></dd></div>
          <div><dt>支付状态</dt><dd><BTag :text="payMap[current.payStatus] || String(current.payStatus)" :type="payType(current.payStatus)" /></dd></div>
          <div><dt>履约状态</dt><dd>{{ fulfillMap[current.fulfillStatus] || current.fulfillStatus }}</dd></div>
          <div v-if="current.payTime"><dt>支付时间</dt><dd>{{ fmt(current.payTime) }}</dd></div>
          <div v-if="current.completeTime"><dt>完成时间</dt><dd>{{ fmt(current.completeTime) }}</dd></div>
          <div v-if="current.cancelReason"><dt>取消原因</dt><dd>{{ current.cancelReason }}</dd></div>
          <div><dt>创建时间</dt><dd>{{ fmt(current.createTime) }}</dd></div>
        </dl>
        <h4>商品明细（按履约维度）</h4>
        <el-empty description="商品明细需订单详情接口（待接 /trade/orders/{id} 明细）" :image-size="80" />
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageOperationOrders, type OrderDTO } from '@/api/dashboard';
import { STATUS_CODES, STATUS_LABELS } from '@/generated/status-contracts';

const loading = ref(false);
const rows = ref<OrderDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; tradeStatus?: number; fulfillStatus?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<OrderDTO>();

const orderTrade = STATUS_CODES.ORDER_TRADE;
const orderPay = STATUS_CODES.ORDER_PAY;
const tradeMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    [orderTrade.WAIT_PAY]: { text: STATUS_LABELS.ORDER_TRADE[orderTrade.WAIT_PAY], type: 'warn' },
    [orderTrade.PAID]: { text: STATUS_LABELS.ORDER_TRADE[orderTrade.PAID], type: 'pri' },
    [orderTrade.CLOSED]: { text: STATUS_LABELS.ORDER_TRADE[orderTrade.CLOSED], type: 'danger' },
    [orderTrade.CANCELLED]: { text: STATUS_LABELS.ORDER_TRADE[orderTrade.CANCELLED], type: 'danger' },
    [orderTrade.COMPLETED]: { text: STATUS_LABELS.ORDER_TRADE[orderTrade.COMPLETED], type: 'ok' }
};
const payMap = STATUS_LABELS.ORDER_PAY as Readonly<Record<number, string>>;
function payType(s: number): 'pri' | 'ok' | 'warn' | 'danger' {
    if (s === orderPay.PAID) return 'ok';
    if (s === orderPay.UNPAID) return 'warn';
    if ([orderPay.REFUNDING, orderPay.PART_REFUNDED, orderPay.REFUNDED].includes(s as 40 | 50 | 60)) return 'danger';
    return 'pri';
}
const fulfillMap = STATUS_LABELS.ORDER_FULFILLMENT as Readonly<Record<number, string>>;

const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }
function money(v?: string) { return v == null ? '0.00' : Number(v).toFixed(2); }
async function load() {
    loading.value = true;
    try {
        const res = await pageOperationOrders({ ...query, keyword: filter.keyword, tradeStatus: filter.tradeStatus, fulfillStatus: filter.fulfillStatus });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('订单列表加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.tradeStatus = filter.fulfillStatus = undefined; query.pageNum = 1; load(); }
function openDetail(row: OrderDTO) { current.value = row; drawerVisible.value = true; }

onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.mobile { color: var(--b1-muted); font-size: 12px; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
.kv { margin: 0 0 18px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
h4 { margin: 0 0 10px; font-size: 13.5px; font-weight: 650; }
</style>
