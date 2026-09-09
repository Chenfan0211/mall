<template>
  <section>
    <h1 class="page-title">送货单追踪</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="送货单号/采购单号" clearable style="width: 220px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="送货状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>送货单</b><span class="cnt">共 {{ total }} 单</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="deliveryNo" label="送货单号" width="200" />
        <el-table-column prop="purchaseNo" label="采购单号" width="200" />
        <el-table-column label="供应商" width="90"><template #default="{ row }">{{ row.supplierId }}</template></el-table-column>
        <el-table-column label="到仓仓库" width="90"><template #default="{ row }">{{ row.warehouseId }}</template></el-table-column>
        <el-table-column label="送货联系人" min-width="150">
          <template #default="{ row }">
            <span>{{ row.contactName || '—' }}</span>
            <span v-if="row.contactMobile" class="mobile">（{{ row.contactMobile }}）</span>
          </template>
        </el-table-column>
        <el-table-column label="车辆" width="110"><template #default="{ row }">{{ row.vehicleNo || '—' }}</template></el-table-column>
        <el-table-column label="预计到仓" width="140"><template #default="{ row }">{{ fmt(row.expectedArrivalTime) }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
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

    <el-drawer v-model="drawerVisible" :title="current?.deliveryNo" size="500px">
      <div v-if="current">
        <dl class="kv">
          <div><dt>采购单号</dt><dd>{{ current.purchaseNo || '—' }}</dd></div>
          <div><dt>供应商</dt><dd>{{ current.supplierId }}</dd></div>
          <div><dt>到仓仓库</dt><dd>{{ current.warehouseId }}</dd></div>
          <div><dt>送货联系人</dt><dd>{{ current.contactName || '—' }}<span v-if="current.contactMobile">（{{ current.contactMobile }}）</span></dd></div>
          <div><dt>车辆号</dt><dd>{{ current.vehicleNo || '—' }}</dd></div>
          <div><dt>预计到仓</dt><dd>{{ fmt(current.expectedArrivalTime) }}</dd></div>
          <div><dt>状态</dt><dd><BTag :text="statusMap[current.status]?.text || String(current.status)" :type="statusMap[current.status]?.type || 'pri'" /></dd></div>
          <div v-if="current.createTime"><dt>创建时间</dt><dd>{{ fmt(current.createTime) }}</dd></div>
        </dl>
        <el-alert type="info" :closable="false" show-icon title="到仓凭证与入库明细（送货量/入库量/差异）需送货单详情接口（待接 /supplier/deliveries/{id}）" />
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, reactive, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageSupplierDeliveries, type DeliveryOrderDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<DeliveryOrderDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<DeliveryOrderDTO>();

// pur_delivery_order.status 10待送货 20送货中 30已到仓 40已收货 50关闭
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待送货', type: 'warn' },
    20: { text: '送货中', type: 'pri' },
    30: { text: '已到仓', type: 'pri' },
    40: { text: '已收货', type: 'ok' },
    50: { text: '已关闭', type: 'danger' }
};
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }

async function load() {
    loading.value = true;
    try {
        const res = await pageSupplierDeliveries({ ...query, keyword: filter.keyword, status: filter.status });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('送货单加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.status = undefined; query.pageNum = 1; load(); }
function openDetail(row: DeliveryOrderDTO) { current.value = row; drawerVisible.value = true; }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.mobile { color: var(--b1-muted); font-size: 12px; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
.kv { margin: 0 0 20px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
</style>
