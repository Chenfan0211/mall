<template>
  <div class="page-panel">
    <BEmpty :text="`「${route.meta.title || '该页面'}」正在建设中`" icon="Hammer">
      <p class="tip">本页将在对应实施阶段按 B1 规范补齐（proposal: revamp-admin-wms-portals）。</p>
    </BEmpty>
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router';
import BEmpty from '@/components/common/BEmpty.vue';

const route = useRoute();
</script>

<style scoped>
.tip { margin: 0; font-size: 12.5px; color: var(--b1-muted); }
</style>
