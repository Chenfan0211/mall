<template>
  <section class="forbidden">
    <div class="forbidden__ico"><BIcon name="Lock" :size="44" :stroke-width="1.4" /></div>
    <h1>403</h1>
    <p>当前账号无权访问该页面</p>
    <span class="forbidden__tip">如需权限，请联系平台管理员在「权限与账号」中分配</span>
    <el-button type="primary" @click="goHome">返回驾驶舱</el-button>
  </section>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router';
import { BIcon } from '@/components/common';

const router = useRouter();
function goHome() {
    router.push('/dashboard');
}
</script>

<style scoped lang="scss">
.forbidden {
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  min-height: 60vh; text-align: center; color: var(--b1-muted);
}
.forbidden__ico {
  display: grid; place-items: center;
  width: 96px; height: 96px; margin-bottom: 18px;
  color: var(--b1-danger); background: var(--b1-danger-soft);
  border-radius: 26px;
}
.forbidden h1 { margin: 0; font-size: 46px; font-weight: 750; color: var(--b1-text); }
.forbidden p { margin: 8px 0 4px; font-size: 15px; color: var(--b1-text); }
.forbidden__tip { margin-bottom: 20px; font-size: 13px; }
</style>
