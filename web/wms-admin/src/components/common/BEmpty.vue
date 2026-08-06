<template>
  <div class="b-empty">
    <div class="b-empty__ico"><BIcon :name="icon" :size="40" :stroke-width="1.4" /></div>
    <p class="b-empty__t">{{ text }}</p>
    <slot />
  </div>
</template>

<script setup lang="ts">
import BIcon from './BIcon.vue';

withDefaults(defineProps<{ text?: string; icon?: string }>(), {
    text: '暂无数据',
    icon: 'Inbox'
});
</script>

<style scoped lang="scss">
.b-empty {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  padding: 48px 20px; color: var(--b1-muted);
}
.b-empty__ico {
  display: grid; place-items: center;
  width: 72px; height: 72px; margin-bottom: 14px;
  color: var(--b1-muted); background: var(--b1-panel2);
  border-radius: 20px;
}
.b-empty__t { margin: 0 0 12px; font-size: 13.5px; }
</style>
