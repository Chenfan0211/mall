<template>
  <section>
    <h1 class="page-title">主管工作台</h1>

    <div class="kpis">
      <div v-for="k in supervisorKpis" :key="k.label" class="kpi">
        <div class="kpi__ic" :class="'t-' + k.tone"><BIcon :name="k.icon" :size="20" /></div>
        <div class="kpi__body">
          <span class="kpi__label">{{ k.label }}</span>
          <b class="kpi__val mono">{{ k.value }}</b>
          <span class="kpi__delta" :class="{ up: k.up, down: !k.up }">
            <BIcon :name="k.up ? 'TrendingUp' : 'TrendingDown'" :size="13" /> {{ k.delta }}
          </span>
        </div>
      </div>
    </div>

    <div class="grid">
      <div class="panel">
        <div class="phead"><b>出库准点率与出库量（近 7 天）</b></div>
        <BChart :option="chartOption" :height="300" />
      </div>
      <div class="panel">
        <div class="phead"><b>优先待办</b><span class="cnt">{{ supervisorTodos.length }} 项</span></div>
        <ul class="todos">
          <li v-for="(t, i) in supervisorTodos" :key="i">
            <span class="dot" :class="'t-' + t.level" />
            <div class="tbody">
              <b>{{ t.title }}</b>
              <span class="desc">{{ t.desc }}</span>
              <span class="time">{{ t.time }}</span>
            </div>
          </li>
        </ul>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { BChart, BIcon } from '@/components/common';
import { supervisorKpis, supervisorTodos, outboundTrend } from '@/data/wms';

const chartOption = computed(() => ({
    tooltip: { trigger: 'axis' },
    legend: { data: ['出库量', '准点率'], right: 10, top: 4, textStyle: { color: '#8a93a7' } },
    grid: { left: 46, right: 52, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: outboundTrend.days, axisLine: { lineStyle: { color: '#d7deea' } }, axisLabel: { color: '#8a93a7' } },
    yAxis: [
        { type: 'value', name: '出库量', splitLine: { lineStyle: { color: '#eef1f6' } }, axisLabel: { color: '#8a93a7' } },
        { type: 'value', name: '准点率', min: 90, max: 100, axisLabel: { color: '#8a93a7', formatter: '{value}%' }, splitLine: { show: false } }
    ],
    series: [
        { name: '出库量', type: 'bar', data: outboundTrend.volume, barWidth: 22, itemStyle: { color: '#3a56a8', borderRadius: [4, 4, 0, 0] } },
        { name: '准点率', type: 'line', yAxisIndex: 1, smooth: true, data: outboundTrend.onTime, lineStyle: { color: '#1f8f6a', width: 2.5 }, itemStyle: { color: '#1f8f6a' } }
    ]
}));
</script>

<style scoped lang="scss">
.kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 16px; }
.kpi { display: flex; gap: 14px; padding: 18px 20px; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.kpi__ic { display: grid; place-items: center; width: 46px; height: 46px; border-radius: 12px; color: #fff; }
.kpi__ic.t-pri { background: var(--b1-pri); } .kpi__ic.t-ok { background: var(--b1-ok); } .kpi__ic.t-warn { background: var(--b1-warn); } .kpi__ic.t-danger { background: var(--b1-danger); }
.kpi__body { display: flex; flex-direction: column; gap: 2px; }
.kpi__label { font-size: 13px; color: var(--b1-muted); }
.kpi__val { font-size: 26px; font-weight: 700; letter-spacing: -0.02em; }
.kpi__delta { display: flex; align-items: center; gap: 4px; font-size: 12px; }
.kpi__delta.up { color: var(--b1-ok); } .kpi__delta.down { color: var(--b1-danger); }
.grid { display: grid; grid-template-columns: 1.6fr 1fr; gap: 16px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.todos { list-style: none; margin: 0; padding: 0 8px 12px; }
.todos li { display: flex; gap: 12px; padding: 13px 12px; border-radius: 10px; }
.todos li:hover { background: var(--b1-panel2); }
.todos .dot { flex: none; width: 9px; height: 9px; margin-top: 6px; border-radius: 50%; }
.todos .dot.t-danger { background: var(--b1-danger); } .todos .dot.t-warn { background: var(--b1-warn); } .todos .dot.t-pri { background: var(--b1-pri); }
.tbody { display: flex; flex-direction: column; gap: 3px; b { font-size: 13.5px; font-weight: 600; } .desc { font-size: 12.5px; color: var(--b1-muted); } .time { font-size: 11.5px; color: var(--b1-muted); } }
</style>
