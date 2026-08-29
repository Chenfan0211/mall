<template>
  <view class="page phone-shell login-page">
    <view class="warehouse-top login-hero">
      <view class="status-row">
        <text>14:49</text>
        <text>WiFi 80</text>
      </view>
      <view class="login-hero-title">
        <text class="eyebrow">WMS MOBILE</text>
        <text class="title">仓配移动端</text>
        <text class="subtle">仓配作业</text>
      </view>
    </view>

    <view class="login-main">

      <view class="section login-panel login-card">
        <view class="login-panel-head">
          <view>
            <text class="section-title">账号登录</text>
          </view>
        </view>
        <view class="form-row">
          <text>账号</text>
          <input v-model="form.username" placeholder="账号" />
        </view>
        <view class="form-row">
          <text>密码</text>
          <input v-model="form.password" password placeholder="密码" />
        </view>
        <button class="primary login-btn" @click="submit">登录进入工作台</button>
        <button class="plain forgot-btn" @click="forgotPassword">忘记密码</button>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { passwordLogin } from '@/api/auth';
import {
    clearWarehouseSession,
    roleFromCode,
    setCurrentRole,
    setWarehouseSession,
    type WarehouseRole
} from '@/stores/warehouse';

const form = reactive({
    username: '',
    password: ''
});
const submitting = ref(false);

async function submit() {
    if (submitting.value) return;
    if (!form.username || !form.password) {
        uni.showToast({ title: '请输入账号和密码', icon: 'none' });
        return;
    }
    submitting.value = true;
    try {
        const result = await passwordLogin({ username: form.username, password: form.password, portalCode: 'warehouse-h5' });
        const token = result.accessToken || result.token;
        if (!token) throw new Error('登录接口未返回 Token');
        const role = result.roles
            ?.map((item) => roleFromCode(item.roleCode))
            .find((item): item is WarehouseRole => item !== undefined);
        if (!role) throw new Error('当前账号没有仓配移动端岗位');
        setCurrentRole(role);
        setWarehouseSession(token, {
            loginUsername: result.account?.username || form.username,
            loginPortalCode: 'warehouse-h5',
            selectedRole: role,
            accountId: Number(result.account?.id || 0)
        });
        if (result.refreshToken) uni.setStorageSync('mall_warehouse_h5_refresh_token', result.refreshToken);
        uni.showToast({ title: '登录成功', icon: 'none' });
        uni.switchTab({ url: '/pages/workbench/index' });
    } catch (error) {
        console.error('[warehouse-h5] 登录失败', error);
        uni.showToast({ title: '登录失败，请检查账号或服务', icon: 'none' });
    } finally {
        submitting.value = false;
    }
}

function forgotPassword() {
    uni.showToast({ title: '请联系仓库主管重置密码', icon: 'none' });
}

onShow(() => {
    clearWarehouseSession();
});
</script>
