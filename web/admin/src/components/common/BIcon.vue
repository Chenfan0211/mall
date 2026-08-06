<template>
  <component :is="iconComp" :size="size" :stroke-width="strokeWidth" :class="['b-icon', className]" />
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { iconRegistry, fallbackIcon } from './icons';

// 统一线性图标封装（Lucide，按需注册见 icons.ts）。用法：<BIcon name="ShoppingCart" :size="18" />
const props = withDefaults(
    defineProps<{
        name: string;
        size?: number;
        strokeWidth?: number;
        className?: string;
    }>(),
    { size: 18, strokeWidth: 1.7, className: '' }
);

const iconComp = computed(() => iconRegistry[props.name] ?? fallbackIcon);
</script>

<style scoped>
.b-icon {
  flex: none;
  vertical-align: middle;
}
</style>
