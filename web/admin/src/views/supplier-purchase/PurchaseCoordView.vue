<template>
  <section>
    <h1 class="page-title">采购协同</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="采购单号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.purchaseStatus" placeholder="采购状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-select v-model="filter.auditStatus" placeholder="审核状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in auditMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>采购单</b><span class="cnt">共 {{ total }} 单</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="purchaseNo" label="采购单号" width="210" />
        <el-table-column label="团期" width="100"><template #default="{ row }">{{ row.periodId ?? '—' }}</template></el-table-column>
        <el-table-column label="供应商" width="90"><template #default="{ row }">{{ row.supplierId }}</template></el-table-column>
        <el-table-column label="到仓仓库" width="90"><template #default="{ row }">{{ row.warehouseId }}</template></el-table-column>
        <el-table-column label="城市" width="80"><template #default="{ row }">{{ cityName(row.cityId) }}</template></el-table-column>
        <el-table-column label="来源" width="100"><template #default="{ row }">{{ sourceMap[row.sourceType!] || '—' }}</template></el-table-column>
        <el-table-column label="配送日" width="110"><template #default="{ row }">{{ row.deliveryDate || '—' }}</template></el-table-column>
        <el-table-column label="审核" width="100"><template #default="{ row }"><BTag :text="auditMap[row.auditStatus]?.text || String(row.auditStatus)" :type="auditMap[row.auditStatus]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="采购状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.purchaseStatus]?.text || String(row.purchaseStatus)" :type="statusMap[row.purchaseStatus]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
            <template v-if="row.auditStatus === 10">
              <span v-perm="'purchase:audit'" class="lnk" @click="audit(row, '通过')">通过</span>
              <span v-perm="'purchase:audit'" class="lnk lnk--danger" @click="audit(row, '退回')">退回</span>
            </template>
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

    <el-drawer v-model="drawerVisible" :title="current?.purchaseNo" size="500px">
      <div v-if="current">
        <dl class="kv">
          <div><dt>团期</dt><dd>{{ current.periodId ?? '—' }}</dd></div>
          <div><dt>供应商</dt><dd>{{ current.supplierId }}</dd></div>
          <div><dt>到仓仓库</dt><dd>{{ current.warehouseId }}</dd></div>
          <div><dt>城市</dt><dd>{{ cityName(current.cityId) }}</dd></div>
          <div><dt>来源</dt><dd>{{ sourceMap[current.sourceType!] || '—' }}</dd></div>
          <div><dt>配送日</dt><dd>{{ current.deliveryDate || '—' }}</dd></div>
          <div><dt>审核状态</dt><dd><BTag :text="auditMap[current.auditStatus]?.text || String(current.auditStatus)" :type="auditMap[current.auditStatus]?.type || 'pri'" /></dd></div>
          <div><dt>采购状态</dt><dd><BTag :text="statusMap[current.purchaseStatus]?.text || String(current.purchaseStatus)" :type="statusMap[current.purchaseStatus]?.type || 'pri'" /></dd></div>
          <div v-if="current.createReason"><dt>创建原因</dt><dd>{{ current.createReason }}</dd></div>
          <div v-if="current.expectedArrivalTime"><dt>预计到仓</dt><dd>{{ fmt(current.expectedArrivalTime) }}</dd></div>
          <div v-if="current.createTime"><dt>创建时间</dt><dd>{{ fmt(current.createTime) }}</dd></div>
        </dl>
        <el-alert type="info" :closable="false" show-icon title="采购明细（SKU/数量/采购价）需采购单详情接口（待接 /supplier/purchases/{id}）" />
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag } from '@/components/common';
import { pagePurchases, type PurchaseOrderDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<PurchaseOrderDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; purchaseStatus?: number; auditStatus?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<PurchaseOrderDTO>();

// pur_purchase_order.purchase_status 10待审核 20已通过 30待送货 40送货中 50已收货（由种子单号后缀反推）
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' },
    20: { text: '已通过', type: 'pri' },
    30: { text: '待送货', type: 'pri' },
    40: { text: '送货中', type: 'pri' },
    50: { text: '已收货', type: 'ok' }
};
// pur_purchase_order.audit_status 10待审核 20通过 30驳回
const auditMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' },
    20: { text: '已通过', type: 'ok' },
    30: { text: '已退回', type: 'danger' }
};
// source_type 1系统截团 2运营创建 3采购员创建 4供应商创建 5缺货补货
const sourceMap: Record<number, string> = { 1: '系统截团', 2: '运营创建', 3: '采购员创建', 4: '供应商创建', 5: '缺货补货' };
const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }

async function load() {
    loading.value = true;
    try {
        const res = await pagePurchases({ ...query, keyword: filter.keyword, purchaseStatus: filter.purchaseStatus, auditStatus: filter.auditStatus });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('采购单加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.purchaseStatus = filter.auditStatus = undefined; query.pageNum = 1; load(); }
function openDetail(row: PurchaseOrderDTO) { current.value = row; drawerVisible.value = true; }

// 采购审核为高风险动作（触发采购/资金），接口就绪前仅二次确认提示，不伪造成功态
function audit(row: PurchaseOrderDTO, label: string) {
    ElMessageBox.confirm(`确认${label}采购单「${row.purchaseNo}」？`, `采购${label}`, { type: 'warning' })
        .then(() => ElMessage.info(`${label}待接 /supplier/purchases/{id}/audit 接口`)).catch(() => {});
}
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
.kv { margin: 0 0 20px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
</style>
