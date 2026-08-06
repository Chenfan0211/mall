<template>
  <section>
    <h1 class="page-title">团期管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="团期名称/编号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>团期列表</b><span class="cnt">共 {{ total }} 期</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="periodNo" label="团期编号" width="200" />
        <el-table-column prop="periodName" label="团期名称" min-width="200" />
        <el-table-column label="城市" width="90"><template #default="{ row }">{{ cityName(row.cityId) }}</template></el-table-column>
        <el-table-column label="采购仓" width="90"><template #default="{ row }">{{ row.warehouseId }}</template></el-table-column>
        <el-table-column label="售卖时段" width="200">
          <template #default="{ row }">{{ fmt(row.saleStartTime) }} ~ {{ fmt(row.saleEndTime) }}</template>
        </el-table-column>
        <el-table-column label="配送" width="110"><template #default="{ row }">{{ (row.deliveryDate || '').slice(0, 10) }}</template></el-table-column>
        <el-table-column label="库存模式" width="100"><template #default="{ row }">{{ row.stockMode === 2 ? '虚拟库存' : '仓库库存' }}</template></el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><BTag :text="statusMap[row.status]?.text || row.status" :type="statusMap[row.status]?.type || 'pri'" /></template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
            <span v-if="row.status === 10" v-perm="'sale:publish'" class="lnk" @click="publish(row)">发布</span>
            <span v-if="row.status === 20" v-perm="'sale:offline'" class="lnk lnk--danger" @click="offline(row)">下架</span>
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

    <PeriodDetailDrawer v-model="drawerVisible" :period="current" :city-name="cityName" @publish="publish" @offline="offline" />
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag } from '@/components/common';
import { pagePublishPeriods, type PublishPeriodDTO } from '@/api/dashboard';
import PeriodDetailDrawer from './components/PeriodDetailDrawer.vue';

const loading = ref(false);
const rows = ref<PublishPeriodDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });
const drawerVisible = ref(false);
const current = ref<PublishPeriodDTO>();

// status 10待发布 20已发布 30已下架 40已过期
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待发布', type: 'warn' },
    20: { text: '已发布', type: 'ok' },
    30: { text: '已下架', type: 'pri' },
    40: { text: '已过期', type: 'danger' }
};
const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : ''; }

async function load() {
    loading.value = true;
    try {
        const res = await pagePublishPeriods({ ...query, keyword: filter.keyword, status: filter.status });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('团期列表加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.status = undefined; query.pageNum = 1; load(); }
function openDetail(row: PublishPeriodDTO) { current.value = row; drawerVisible.value = true; }

// 发布/下架为高风险操作，接口就绪前仅提示，不伪造成功态
function publish(row: PublishPeriodDTO) {
    ElMessage.info(`发布「${row.periodName}」需走发布校验（待接团期发布接口）`);
}
function offline(row: PublishPeriodDTO) {
    ElMessageBox.confirm(`确认下架「${row.periodName}」？下架后用户不可再下单。`, '下架确认', { type: 'warning' })
        .then(() => ElMessage.info('下架待接团期下架接口')).catch(() => {});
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
</style>
