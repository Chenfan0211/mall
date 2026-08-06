<template>
  <div class="b-skel" :class="`b-skel--${variant}`" role="status" aria-busy="true" aria-live="polite">
    <!-- 卡片骨架：标题条 + 若干正文行 -->
    <template v-if="variant === 'card'">
      <div v-for="i in count" :key="i" class="b-skel__card">
        <span class="b-skel__bar b-skel__bar--title"></span>
        <span v-for="n in rows" :key="n" class="b-skel__bar" :style="lastRowStyle(n)"></span>
      </div>
    </template>
    <!-- 表格骨架：表头 + 若干行 -->
    <template v-else-if="variant === 'table'">
      <div class="b-skel__thead">
        <span v-for="c in cols" :key="`h${c}`" class="b-skel__bar"></span>
      </div>
      <div v-for="r in rows" :key="`r${r}`" class="b-skel__trow">
        <span v-for="c in cols" :key="`c${r}-${c}`" class="b-skel__bar"></span>
      </div>
    </template>
    <!-- 文本骨架：若干等宽行，末行收窄 -->
    <template v-else>
      <span v-for="n in rows" :key="n" class="b-skel__bar" :style="lastRowStyle(n)"></span>
    </template>
  </div>
</template>

<script setup lang="ts">
// 通用加载骨架。数据接入（联调）阶段用于替代空白/闪烁：<BSkeleton variant="table" :rows="6" :cols="5" />
const props = withDefaults(
    defineProps<{
        // 形态：text 文本 / card 卡片 / table 表格
        variant?: 'text' | 'card' | 'table';
        // 文本/卡片正文行数，或表格数据行数
        rows?: number;
        // card 形态的卡片个数
        count?: number;
        // table 形态的列数
        cols?: number;
    }>(),
    { variant: 'text', rows: 3, count: 1, cols: 5 }
);

// 末行收窄，模拟真实段落
function lastRowStyle(n: number) {
    return n === props.rows && props.rows > 1 ? { width: '62%' } : undefined;
}
</script>

<style scoped lang="scss">
.b-skel { width: 100%; }
.b-skel__bar {
  display: block; height: 14px; margin-bottom: 12px;
  border-radius: 7px;
  background: linear-gradient(90deg, var(--b1-panel2) 25%, var(--b1-bd) 37%, var(--b1-panel2) 63%);
  background-size: 400% 100%;
  animation: b-skel-shimmer 1.4s ease infinite;
}
.b-skel__bar:last-child { margin-bottom: 0; }
.b-skel__bar--title { width: 40%; height: 18px; margin-bottom: 16px; }

.b-skel__card {
  padding: 20px; margin-bottom: 16px;
  background: var(--b1-panel); border: 1px solid var(--b1-bd);
  border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2);
}
.b-skel__card:last-child { margin-bottom: 0; }

.b-skel--table {
  padding: 4px 0; background: var(--b1-panel);
  border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg);
  overflow: hidden;
}
.b-skel__thead, .b-skel__trow {
  display: flex; gap: 24px; align-items: center;
  padding: 14px 20px;
}
.b-skel__thead { border-bottom: 1px solid var(--b1-bd); }
.b-skel__trow { border-bottom: 1px solid var(--b1-bd); }
.b-skel__trow:last-child { border-bottom: 0; }
.b-skel__thead .b-skel__bar, .b-skel__trow .b-skel__bar { flex: 1; margin-bottom: 0; }
.b-skel__thead .b-skel__bar { height: 12px; }

@keyframes b-skel-shimmer {
  0% { background-position: 100% 50%; }
  100% { background-position: 0 50%; }
}
@media (prefers-reduced-motion: reduce) {
  .b-skel__bar { animation: none; }
}
</style>
