<template>
  <section>
    <h1 class="page-title">供应商管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="供应商名称/编号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="合作状态" clearable style="width: 130px">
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
      <div class="phead"><b>供应商列表</b><span class="cnt">共 {{ total }} 家</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="supplierNo" label="供应商编号" width="200" />
        <el-table-column prop="supplierName" label="供应商" min-width="150" />
        <el-table-column label="城市" width="90"><template #default="{ row }">{{ cityName(row.cityId) }}</template></el-table-column>
        <el-table-column label="要求押金" width="130"><template #default="{ row }"><span class="mono">¥{{ money(row.depositRequiredAmount) }}</span></template></el-table-column>
        <el-table-column label="审核" width="100"><template #default="{ row }"><BTag :text="auditMap[row.auditStatus]?.text || String(row.auditStatus)" :type="auditMap[row.auditStatus]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="合作状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
            <span v-if="row.auditStatus === 10" v-perm="'supplier:audit'" class="lnk" @click="audit(row, '通过')">通过</span>
            <span v-if="row.auditStatus === 10" v-perm="'supplier:audit'" class="lnk lnk--danger" @click="audit(row, '驳回')">驳回</span>
            <span v-if="row.status === 1" v-perm="'supplier:status'" class="lnk lnk--danger" @click="toggle(row, '停用')">停用</span>
            <span v-else-if="row.status === 2" v-perm="'supplier:status'" class="lnk" @click="toggle(row, '启用')">启用</span>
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

    <el-drawer v-model="drawerVisible" :title="current?.supplierName" size="520px">
      <div v-if="current">
        <h4><BIcon name="FileBadge" :size="16" /> 供应商信息</h4>
        <dl class="kv">
          <div><dt>供应商编号</dt><dd>{{ current.supplierNo }}</dd></div>
          <div><dt>供应商名称</dt><dd>{{ current.supplierName }}</dd></div>
          <div><dt>所属城市</dt><dd>{{ cityName(current.cityId) }}</dd></div>
          <div><dt>要求押金</dt><dd class="mono">¥{{ money(current.depositRequiredAmount) }}</dd></div>
          <div><dt>审核状态</dt><dd><BTag :text="auditMap[current.auditStatus]?.text || String(current.auditStatus)" :type="auditMap[current.auditStatus]?.type || 'pri'" /></dd></div>
          <div><dt>合作状态</dt><dd><BTag :text="statusMap[current.status]?.text || String(current.status)" :type="statusMap[current.status]?.type || 'pri'" /></dd></div>
          <div v-if="current.remark"><dt>备注</dt><dd>{{ current.remark }}</dd></div>
          <div v-if="current.createTime"><dt>入驻时间</dt><dd>{{ fmt(current.createTime) }}</dd></div>
        </dl>
        <el-alert type="info" :closable="false" show-icon title="资质、合同、联系人明细需供应商详情接口（待接 /supplier/profiles/{id}）" />
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageSupplierProfiles, type SupplierProfileDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<SupplierProfileDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; status?: number; auditStatus?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<SupplierProfileDTO>();

// sup_supplier.status 1正常 2停用 3拉黑
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    1: { text: '正常', type: 'ok' },
    2: { text: '停用', type: 'warn' },
    3: { text: '拉黑', type: 'danger' }
};
// sup_supplier.audit_status 10待审核 20通过 30驳回
const auditMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' },
    20: { text: '已通过', type: 'ok' },
    30: { text: '已驳回', type: 'danger' }
};
const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }
function money(v?: number) { return v == null ? '0.00' : Number(v).toFixed(2); }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }

async function load() {
    loading.value = true;
    try {
        const res = await pageSupplierProfiles({ ...query, keyword: filter.keyword, status: filter.status, auditStatus: filter.auditStatus });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('供应商列表加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.status = filter.auditStatus = undefined; query.pageNum = 1; load(); }
function openDetail(row: SupplierProfileDTO) { current.value = row; drawerVisible.value = true; }

// 供应商准入审核 / 停用启用为高风险动作，接口就绪前仅二次确认提示，不伪造成功态
function audit(row: SupplierProfileDTO, label: string) {
    ElMessageBox.confirm(`确认${label}供应商「${row.supplierName}」资质？`, `资质${label}`, { type: 'warning' })
        .then(() => ElMessage.info(`${label}待接 /supplier/profiles/{id}/audit 接口`)).catch(() => {});
}
function toggle(row: SupplierProfileDTO, label: string) {
    ElMessageBox.confirm(`确认${label}供应商「${row.supplierName}」？${label === '停用' ? '停用后不可参与新采购。' : ''}`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.info(`${label}待接 /supplier/profiles/{id}/status 接口`)).catch(() => {});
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
h4 { display: flex; align-items: center; gap: 7px; margin: 0 0 12px; font-size: 13.5px; font-weight: 650; }
.kv { margin: 0 0 20px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
</style>
