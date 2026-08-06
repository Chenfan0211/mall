<template>
  <div ref="el" class="b-chart" :style="{ height: height + 'px' }" />
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';
import * as echarts from 'echarts/core';
import { LineChart, BarChart } from 'echarts/charts';
import {
    GridComponent,
    TooltipComponent,
    LegendComponent,
    DataZoomComponent
} from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';

// ECharts 按需注册，避免全量打包
echarts.use([
    LineChart,
    BarChart,
    GridComponent,
    TooltipComponent,
    LegendComponent,
    DataZoomComponent,
    CanvasRenderer
]);

const props = withDefaults(defineProps<{ option: Record<string, unknown>; height?: number }>(), {
    height: 300
});

const el = ref<HTMLElement>();
let chart: echarts.ECharts | null = null;

function render() {
    if (!el.value) return;
    if (!chart) chart = echarts.init(el.value);
    chart.setOption(props.option, true);
}

function resize() {
    chart?.resize();
}

onMounted(() => {
    render();
    window.addEventListener('resize', resize);
});

watch(() => props.option, render, { deep: true });

onBeforeUnmount(() => {
    window.removeEventListener('resize', resize);
    chart?.dispose();
    chart = null;
});
</script>

<style scoped>
.b-chart { width: 100%; }
</style>
