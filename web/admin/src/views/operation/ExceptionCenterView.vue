<template>
  <section>
    <h1 class="page-title">异常中心</h1>
    <div class="cards">
      <BKpiCard label="待处理" :value="counts.pending" delta="<span>需跟进</span>" icon="TriangleAlert" color="danger" variant="b" />
      <BKpiCard label="处理中" :value="counts.processing" delta="<span>跟进中</span>" icon="Loader" color="pri" variant="b" />
      <BKpiCard label="P0 紧急" :value="counts.p0" delta="<span>需立即处理</span>" icon="CircleAlert" color="warn" variant="b" />
      <BKpiCard label="已闭环" :value="counts.closed" delta="<span>累计</span>" icon="CircleCheck" color="ok" variant="b" />
    </div>
    <div class="panel">
      <BFilterBar>
        <el-select v-model="filter.sourceModule" placeholder="全部模块" clearable style="width: 140px">
          <el-option v-for="m in modules" :key="m.v" :label="m.l" :value="m.v" />
        </el-select>
        <el-select v-model="filter.priority" placeholder="全部优先级" clearable style="width: 140px">
          <el-option label="P0" :value="1" /><el-option label="P1" :value="2" /><el-option label="P2" :value="3" />
        </el-select>
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="待处理" :value="10" /><el-option label="处理中" :value="20" /><el-option label="已关闭" :value="40" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="load">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>异常列表</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="exceptionNo" label="异常号" width="190" />
        <el-table-column label="优先级" width="90">
          <template #default="{ row }"><span class="pri" :class="`pri--${priLabel(row.priority)}`">{{ priLabel(row.priority) }}</span></template>
        </el-table-column>
        <el-table-column prop="title" label="异常描述" min-width="260" />
        <el-table-column label="模块" width="90"><template #default="{ row }">{{ moduleLabel(row.sourceModule) }}</template></el-table-column>
        <el-table-column prop="ownerAccountId" label="责任方" width="100" />
        <el-table-column label="发生时间" width="140"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><BTag :text="statusText[row.status] || row.status" :type="statusType(row.status)" /></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="act(row, '处理')">处理</span>
            <span class="lnk" @click="act(row, '关闭')">关闭</span>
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
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BTag, BKpiCard } from '@/components/common';
import { pageOperationExceptions, getOperationDashboardSummary, type ExceptionRecordDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<ExceptionRecordDTO[]>([]);
const total = ref(0);
const counts = reactive({ pending: 0, processing: 0, p0: 0, closed: 0 });
const filter = reactive<{ sourceModule?: string; priority?: number; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });

const modules = [
    { v: 'wms', l: '仓配' }, { v: 'delivery', l: '配送' }, { v: 'trade', l: '交易' },
    { v: 'pay', l: '支付' }, { v: 'finance', l: '资金' }, { v: 'aftersale', l: '售后' },
    { v: 'supplier', l: '供应商' }
];
const moduleMap: Record<string, string> = Object.fromEntries(modules.map((m) => [m.v, m.l]));
// 状态 10待处理 20处理中 30已处理 40关闭
const statusText: Record<number, string> = { 10: '待处理', 20: '处理中', 30: '已处理', 40: '已关闭' };
function moduleLabel(m?: string) { return m ? moduleMap[m] ?? m : '—'; }
// 优先级 1基：1→P0 2→P1 3→P2
function priLabel(p?: number) { return p === 1 ? 'P0' : p === 3 ? 'P2' : 'P1'; }
function statusType(s: number): 'pri' | 'ok' | 'warn' | 'danger' {
    if (s === 10) return 'danger';
    if (s === 20) return 'pri';
    return 'ok';
}
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : ''; }

async function load() {
    loading.value = true;
    try {
        const [page, summary] = await Promise.all([
            pageOperationExceptions({ ...query, sourceModule: filter.sourceModule, priority: filter.priority, status: filter.status }),
            getOperationDashboardSummary()
        ]);
        rows.value = page.list;
        total.value = page.total;
        counts.pending = summary.pendingExceptionCount;
        counts.processing = summary.processingExceptionCount;
        counts.p0 = summary.highPriorityExceptionCount;
        counts.closed = summary.closedExceptionCount;
    } catch {
        ElMessage.error('异常列表加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.sourceModule = undefined; filter.priority = filter.status = undefined; query.pageNum = 1; load(); }
function act(row: ExceptionRecordDTO, label: string) { ElMessage.info(`${label}：${row.title}（待接异常处理接口）`); }

onMounted(load);
</script>

<style scoped lang="scss">
.cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.pri { padding: 2px 8px; font-size: 11px; font-weight: 700; border-radius: 6px; }
.pri--P0 { color: var(--b1-danger); background: var(--b1-danger-soft); }
.pri--P1 { color: var(--b1-warn); background: var(--b1-warn-soft); }
.pri--P2 { color: var(--b1-pri); background: var(--b1-pri-soft); }
.lnk { margin-right: 14px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
@media (max-width: 1180px) { .cards { grid-template-columns: repeat(2, 1fr); } }
</style>
