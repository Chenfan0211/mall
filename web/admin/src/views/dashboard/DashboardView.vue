<template>
  <section class="dash">
    <div class="head">
      <div>
        <h1 class="page-title">运营驾驶舱</h1>
        <p class="sub">核心经营指标与待办异常概览</p>
      </div>
      <div class="act">
        <el-button><BIcon name="Download" :size="16" /> 导出</el-button>
        <el-button type="primary" :loading="loading" @click="load"><BIcon name="RefreshCw" :size="16" /> 刷新</el-button>
      </div>
    </div>

    <div class="cards">
      <template v-if="loading">
        <BSkeleton v-for="n in 4" :key="n" variant="card" />
      </template>
      <BKpiCard
        v-for="k in kpis"
        v-else
        :key="k.label"
        :label="k.label"
        :value="k.value"
        :delta="k.delta"
        :icon="k.icon"
        :color="k.color"
        :trend="k.trend"
      />
    </div>

    <div class="grid">
      <div class="panel">
        <div class="phead"><b><BIcon name="LineChart" :size="18" /> 近 7 日 GMV / 订单趋势</b></div>
        <BSkeleton v-if="loading" variant="card" style="margin: 16px" />
        <BChart v-else :option="trendOption" :height="300" />
      </div>
      <div class="panel">
        <div class="phead"><b><BIcon name="ListTodo" :size="18" /> 优先待办</b><span class="lnk" @click="go('/operation/todo')">全部</span></div>
        <div class="todo">
          <BSkeleton v-if="loading" variant="text" :rows="5" style="padding: 12px 20px" />
          <template v-else>
            <div v-for="t in topTodos" :key="t.todoNo" class="todo__row">
              <span class="pri" :class="`pri--${priLabel(t.priority)}`">{{ priLabel(t.priority) }}</span>
              <div class="todo__body">
                <div class="todo__t">{{ t.title }}</div>
                <div class="todo__s">{{ roleName(t.processRoleCode) }}</div>
              </div>
              <span class="todo__due">{{ fmtDue(t.dueTime) }}</span>
            </div>
            <div v-if="!topTodos.length" class="todo__empty">暂无待办</div>
          </template>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { BIcon, BKpiCard, BChart, BSkeleton } from '@/components/common';
import {
    getOperationDashboardSummary,
    getDashboardTrend,
    type OperationDashboardSummary,
    type DashboardTrend,
    type OperationTodoCard
} from '@/api/dashboard';

interface KpiCard {
    label: string;
    value: string | number;
    delta: string;
    icon: string;
    color: 'pri' | 'ok' | 'warn' | 'danger';
    trend: 'up' | 'down' | '';
}

const router = useRouter();
const loading = ref(true);
const summary = ref<OperationDashboardSummary>();
const trend = ref<DashboardTrend>();

// 后端 process_role_code 为小写下划线码；兼容旧大写码
const roleNameMap: Record<string, string> = {
    platform_admin: '平台管理员', city_operator: '城市运营', buyer: '采购员',
    aftersale: '售后专员', finance: '财务', warehouse: '仓配', risk: '风控',
    driver: '司机', station_leader: '团长', supplier: '供应商'
};
function roleName(code?: string) { return code ? roleNameMap[code] ?? code : '—'; }
// 待办/异常优先级均为 1 基：1→P0 2→P1 3→P2（见 op_todo/op_exception_record.priority 注释）
function priLabel(p?: number) { return p === 1 ? 'P0' : p === 3 ? 'P2' : 'P1'; }
function fmtDue(s?: string) { return s ? s.slice(5, 16) : ''; }

const topTodos = computed<OperationTodoCard[]>(() => summary.value?.urgentTodos.slice(0, 5) ?? []);

// KPI：GMV/订单来自报表趋势（后端缺口，暂 mock）；待办/异常来自 operation summary（真实接口形态）
const kpis = computed<KpiCard[]>(() => {
    const s = summary.value; const t = trend.value;
    return [
        { label: '今日 GMV', value: t?.gmvToday ?? '—', delta: `<span>环比昨日</span> ${t?.gmvDelta ?? ''}`, icon: 'TrendingUp', color: 'pri', trend: 'up' },
        { label: '今日订单', value: t?.ordersToday ?? '—', delta: `<span>环比昨日</span> ${t?.ordersDelta ?? ''}`, icon: 'ClipboardList', color: 'ok', trend: 'up' },
        { label: '待处理待办', value: s?.pendingTodoCount ?? 0, delta: `<span>超时</span> ${s?.timeoutTodoCount ?? 0} 项`, icon: 'ListTodo', color: 'warn', trend: '' },
        { label: '待处理异常', value: s?.pendingExceptionCount ?? 0, delta: `<span>其中 P0</span> ${s?.highPriorityExceptionCount ?? 0} 项`, icon: 'TriangleAlert', color: 'danger', trend: '' }
    ];
});

function go(path: string) { router.push(path); }

async function load() {
    loading.value = true;
    try {
        const [s, t] = await Promise.all([getOperationDashboardSummary(), getDashboardTrend()]);
        summary.value = s;
        trend.value = t;
    } catch {
        ElMessage.error('驾驶舱数据加载失败');
    } finally {
        loading.value = false;
    }
}

onMounted(load);

const trendOption = computed(() => ({
    tooltip: { trigger: 'axis' },
    legend: { data: ['GMV(万)', '订单'], bottom: 0, textStyle: { color: '#8a93a7' } },
    grid: { left: 44, right: 48, top: 20, bottom: 40 },
    xAxis: { type: 'category', data: trend.value?.days ?? [], axisLine: { lineStyle: { color: '#e3e8f0' } }, axisLabel: { color: '#8a93a7' } },
    yAxis: [
        { type: 'value', splitLine: { lineStyle: { color: 'rgba(22,34,61,.06)' } }, axisLabel: { color: '#8a93a7' } },
        { type: 'value', splitLine: { show: false }, axisLabel: { color: '#8a93a7' } }
    ],
    series: [
        {
            name: 'GMV(万)', type: 'line', smooth: true, data: trend.value?.gmv ?? [],
            itemStyle: { color: '#3a56a8' }, lineStyle: { width: 2.4 },
            areaStyle: { color: 'rgba(58,86,168,.14)' },
            symbol: 'circle', symbolSize: 7
        },
        {
            name: '订单', type: 'line', smooth: true, yAxisIndex: 1, data: trend.value?.orders ?? [],
            itemStyle: { color: '#1f8f6a' }, lineStyle: { width: 2.4 },
            symbol: 'circle', symbolSize: 7
        }
    ]
}));
</script>

<style scoped lang="scss">
.head { display: flex; align-items: flex-start; margin-bottom: 20px; }
.head .sub { margin: 6px 0 0; font-size: 13.5px; color: var(--b1-muted); }
.head .act { display: flex; gap: 9px; margin-left: auto; }
.cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.grid { display: grid; grid-template-columns: 1.6fr 1fr; gap: 20px; }
.panel {
  overflow: hidden;
  background: var(--b1-panel);
  border: 1px solid var(--b1-bd);
  border-radius: var(--b1-rad-lg);
  box-shadow: var(--b1-sh2);
}
.phead {
  display: flex; align-items: center; padding: 16px 20px;
  b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; }
  .lnk { margin-left: auto; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
}
.todo__row { display: flex; align-items: center; gap: 12px; padding: 12px 20px; border-top: 1px solid var(--b1-bd); }
.pri { padding: 2px 8px; font-size: 11px; font-weight: 700; border-radius: 6px; }
.pri--P0 { color: var(--b1-danger); background: var(--b1-danger-soft); }
.pri--P1 { color: var(--b1-warn); background: var(--b1-warn-soft); }
.pri--P2 { color: var(--b1-pri); background: var(--b1-pri-soft); }
.todo__body { flex: 1; min-width: 0; }
.todo__t { font-size: 13px; font-weight: 600; color: var(--b1-text); }
.todo__s { margin-top: 3px; font-size: 12px; color: var(--b1-muted); }
.todo__due { font-size: 12px; color: var(--b1-muted); white-space: nowrap; }
.todo__empty { padding: 28px; font-size: 13px; color: var(--b1-muted); text-align: center; }
@media (max-width: 1180px) {
  .cards { grid-template-columns: repeat(2, 1fr); }
  .grid { grid-template-columns: 1fr; }
}
</style>
