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
            <span v-if="canCancel(row)" v-perm="'trade:cancel'" class="lnk lnk--danger" @click="cancel(row)">取消</span>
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
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag } from '@/components/common';
import { pageOperationOrders, type OrderDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<OrderDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; tradeStatus?: number; fulfillStatus?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<OrderDTO>();

// trade_status 10待支付 20已支付 30已关闭 40已取消 50已完成
const tradeMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待支付', type: 'warn' },
    20: { text: '已支付', type: 'pri' },
    30: { text: '已关闭', type: 'danger' },
    40: { text: '已取消', type: 'danger' },
    50: { text: '已完成', type: 'ok' }
};
// pay_status 10未支付 20支付处理中 30已支付 40退款中 50部分退款 60已退款
const payMap: Record<number, string> = { 10: '未支付', 20: '处理中', 30: '已支付', 40: '退款中', 50: '部分退款', 60: '已退款' };
function payType(s: number): 'pri' | 'ok' | 'warn' | 'danger' {
    if (s === 30) return 'ok';
    if (s === 10) return 'warn';
    if (s >= 40) return 'danger';
    return 'pri';
}
// fulfill_status 10待截团 20待采购 30待入库 40待分拣 50待配送 60待自提 70已自提
const fulfillMap: Record<number, string> = { 10: '待截团', 20: '待采购', 30: '待入库', 40: '待分拣', 50: '待配送', 60: '待自提', 70: '已自提' };

const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }
function money(v?: string) { return v == null ? '0.00' : Number(v).toFixed(2); }
// 仅未终结（待支付/已支付）订单可取消
function canCancel(row: OrderDTO) { return row.tradeStatus === 10 || row.tradeStatus === 20; }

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

// 取消订单为高风险操作（触发退款），接口就绪前仅二次确认提示，不伪造成功态
function cancel(row: OrderDTO) {
    ElMessageBox.confirm(`确认取消订单「${row.orderNo}」？取消后将触发退款流程。`, '取消订单', { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '再想想' })
        .then(() => ElMessage.info('取消订单待接 /trade/orders/{id}/cancel 接口')).catch(() => {});
}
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
