<template>
  <section>
    <h1 class="page-title">商品中心</h1>
    <div class="panel">
      <el-tabs v-model="tab" class="b-tabs">
        <el-tab-pane label="商品列表" name="products">
          <ProductListTab />
        </el-tab-pane>
        <el-tab-pane label="展示类目" name="display">
          <DisplayCategoryTab />
        </el-tab-pane>
        <el-tab-pane label="统计类目" name="stat">
          <StatCategoryTab />
        </el-tab-pane>
        <el-tab-pane label="榜单标签" name="rank">
          <RankTagTab />
        </el-tab-pane>
      </el-tabs>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import ProductListTab from './tabs/ProductListTab.vue';
import DisplayCategoryTab from './tabs/DisplayCategoryTab.vue';
import StatCategoryTab from './tabs/StatCategoryTab.vue';
import RankTagTab from './tabs/RankTagTab.vue';

const tab = ref('products');
</script>

<style scoped lang="scss">
.panel {
  background: var(--b1-panel);
  border: 1px solid var(--b1-bd);
  border-radius: var(--b1-rad-lg);
  box-shadow: var(--b1-sh2);
}
.b-tabs { padding: 8px 20px 20px; }
</style>
