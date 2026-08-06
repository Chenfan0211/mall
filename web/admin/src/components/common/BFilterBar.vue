<template>
  <div class="b-filter">
    <div class="b-filter__fields"><slot /></div>
    <div class="b-filter__actions"><slot name="actions" /></div>
  </div>
</template>

<script setup lang="ts">
// 筛选区容器。默认插槽放筛选项，actions 插槽放查询/重置按钮。
</script>

<style scoped lang="scss">
.b-filter {
  display: flex; flex-wrap: wrap; gap: 10px; align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid var(--b1-bd);
}
.b-filter__fields { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.b-filter__actions { display: flex; gap: 8px; margin-left: auto; }
</style>
