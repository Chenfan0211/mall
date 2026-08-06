<template>
  <span class="b-tag" :class="`b-tag--${type}`"><em />{{ text }}</span>
</template>

<script setup lang="ts">
// 状态标签。type: pri(信息进行中) / ok(成功) / warn(警告) / danger(危险)
withDefaults(defineProps<{ text: string; type?: 'pri' | 'ok' | 'warn' | 'danger' }>(), {
    type: 'pri'
});
</script>

<style scoped lang="scss">
.b-tag {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 4px 10px;
  font-size: 12px; font-weight: 600;
  border-radius: 7px;
}
.b-tag em { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
.b-tag--pri { color: var(--b1-pri); background: var(--b1-pri-soft); }
.b-tag--ok { color: var(--b1-ok); background: var(--b1-ok-soft); }
.b-tag--warn { color: var(--b1-warn); background: var(--b1-warn-soft); }
.b-tag--danger { color: var(--b1-danger); background: var(--b1-danger-soft); }
</style>
