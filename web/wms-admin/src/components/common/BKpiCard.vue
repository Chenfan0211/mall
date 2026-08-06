<template>
  <div class="kpi" :class="`kpi--${variant}`" :style="cssVars">
    <div class="kpi__head">
      <div v-if="variant === 'b'" class="kpi__ico"><BIcon :name="icon" :size="17" /></div>
      <span class="kpi__k">{{ label }}</span>
    </div>
    <div class="kpi__v mono">{{ value }}</div>
    <div class="kpi__d" :class="{ 'is-down': trend === 'down' }">
      <BIcon v-if="trend" :name="trend === 'up' ? 'TrendingUp' : 'TrendingDown'" :size="14" />
      <span v-html="delta" />
    </div>
    <div v-if="variant === 'a'" class="kpi__bico"><BIcon :name="icon" :size="30" /></div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import BIcon from './BIcon.vue';

// KPI 指标卡。variant=a 左色条+淡化大角标；variant=b 图标底+近黑数值。
const props = withDefaults(
    defineProps<{
        label: string;
        value: string | number;
        delta?: string;
        icon?: string;
        color?: 'pri' | 'ok' | 'warn' | 'danger';
        variant?: 'a' | 'b';
        trend?: 'up' | 'down' | '';
    }>(),
    { delta: '', icon: 'BarChart3', color: 'pri', variant: 'a', trend: '' }
);

const cssVars = computed(() => ({
    '--c': `var(--b1-${props.color})`,
    '--cs': `var(--b1-${props.color}-soft)`
}));
</script>

<style scoped lang="scss">
.kpi {
  position: relative;
  overflow: hidden;
  padding: 20px 22px;
  background: var(--b1-panel);
  border: 1px solid var(--b1-bd);
  border-radius: var(--b1-rad-lg);
  box-shadow: var(--b1-sh1);
}
.kpi--a {
  min-height: 120px;
  border-left: 4px solid var(--c);
}
.kpi__head { display: flex; align-items: center; gap: 10px; }
.kpi__ico {
  display: grid; place-items: center;
  width: 33px; height: 33px;
  color: var(--c); background: var(--cs);
  border-radius: 9px;
}
.kpi__k { color: var(--b1-text2); font-size: 13px; font-weight: 500; }
.kpi--b .kpi__k { color: var(--b1-muted); font-size: 12.5px; }
.kpi__v {
  margin-top: 12px;
  font-size: 32px; font-weight: 700; letter-spacing: -0.03em;
  color: var(--c);
}
.kpi--b .kpi__v { color: var(--b1-text); }
.kpi__d {
  display: inline-flex; align-items: center; gap: 4px;
  margin-top: 8px; font-size: 12px; font-weight: 600; color: var(--b1-ok);
}
.kpi__d.is-down { color: var(--b1-danger); }
.kpi__d :deep(span) { font-weight: 400; color: var(--b1-muted); }
.kpi__bico {
  position: absolute; right: 16px; top: 50%; transform: translateY(-50%);
  display: grid; place-items: center;
  width: 64px; height: 64px;
  color: var(--c); background: var(--cs);
  border-radius: 16px; opacity: 0.5;
}
</style>
