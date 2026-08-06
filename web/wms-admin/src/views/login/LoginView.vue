<template>
  <main class="login-page">
    <section class="login-card">
      <div class="login-copy">
        <span class="eyebrow">Warehouse console</span>
        <h1>WMS 仓库后台</h1>
        <p>围绕入库、库存、出库、配送和回仓处理仓库作业。</p>
      </div>
      <el-form class="login-form" :model="form" label-position="top" @submit.prevent="submit">
        <el-form-item label="账号">
          <el-input v-model="form.username" placeholder="请输入仓库后台账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" size="large" class="login-button" @click="submit">登录</el-button>
      </el-form>
    </section>
  </main>
</template>

<script setup lang="ts">
import { reactive } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { passwordLogin } from '@/api/auth';
import { useSessionStore } from '@/store/session';
import { USE_MOCK } from '@/mock';
import { roleCodeByUsername } from '@/mock/permission';

const router = useRouter();
const sessionStore = useSessionStore();
const form = reactive({
    username: '',
    password: ''
});

async function submit() {
    // 假数据模式：任意账号密码直接登录，不依赖后端
    // 角色按用户名推断（wms_in=收货组、wms_out=出库组、wms_dlv=配送组），用于演示菜单/按钮权限；其余默认仓库主管
    if (USE_MOCK) {
        const username = form.username || '仓库主管';
        sessionStore.setSession('mock-token', username, roleCodeByUsername(username));
        router.push('/supervisor');
        return;
    }
    try {
        const result = await passwordLogin({ ...form, portalCode: 'wms-admin' });
        sessionStore.setSession(result.accessToken || result.token || '', result.account?.username || form.username);
        router.push('/supervisor');
    } catch {
        ElMessage.error('登录失败，请检查账号或后端服务');
    }
}
</script>

<style lang="scss" scoped>
.login-page {
  display: grid;
  min-height: 100vh;
  place-items: center;
  padding: 40px;
  background:
    radial-gradient(circle at top right, rgba(23, 105, 170, 0.14), transparent 30%),
    var(--b1-bg);
}

.login-card {
  display: grid;
  grid-template-columns: 1.1fr 420px;
  width: min(940px, 100%);
  overflow: hidden;
  background: #ffffff;
  border: 1px solid var(--b1-bd2);
  border-radius: 8px;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.18);
}

.login-copy {
  padding: 56px;
  color: #ffffff;
  background: #152340;
}

.eyebrow {
  color: #cbd5e1;
  font-size: 12px;
  text-transform: uppercase;
}

h1 {
  margin: 20px 0 16px;
  font-size: 34px;
  line-height: 1.2;
}

p {
  width: 82%;
  margin: 0;
  color: #cbd5e1;
  line-height: 1.8;
}

.login-form {
  padding: 56px 40px;
}

.login-button {
  width: 100%;
}
</style>
