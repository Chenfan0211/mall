<template>
  <span class="b-progress">
    <span class="b-progress__track"><i :style="{ width: pct + '%', background: `var(--b1-${color})` }" /></span>
    <span v-if="showText" class="b-progress__t mono">{{ pct }}%</span>
  </span>
</template>

<script setup lang="ts">
// 进度条水位。pct 0-100，color 语义色
withDefaults(
    defineProps<{ pct: number; color?: 'pri' | 'ok' | 'warn' | 'danger'; showText?: boolean }>(),
    { color: 'pri', showText: true }
);
</script>

<style scoped lang="scss">
.b-progress { display: inline-flex; align-items: center; gap: 8px; }
.b-progress__track {
  display: inline-block; width: 110px; height: 7px;
  overflow: hidden; background: #eef1f6; border-radius: 5px;
}
.b-progress__track i { display: block; height: 100%; border-radius: 5px; }
.b-progress__t { font-size: 12px; color: var(--b1-muted); }
</style>
