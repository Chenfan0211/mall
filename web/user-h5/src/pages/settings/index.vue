<template>
  <view class="service-page shop-page settings-page" data-m-page="settings">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">设置</b>
        <span class="uni-inline-text">账号安全</span>
      </view>
    </view>

    <view class="service-list">
      <view class="settings-card">
        <view>
          <b class="uni-inline-bold">账号信息</b>
          <span class="uni-inline-text">微信昵称 {{ security?.nickname || state.user.nickname }}<br />手机号 {{ security?.mobile || state.user.mobile }}</span>
        </view>
        <button class="uni-inline-bold service-action used" @click="goMine">返回</button>
      </view>

      <view class="settings-card">
        <view>
          <b class="uni-inline-bold">协议与隐私</b>
          <span class="uni-inline-text">查看用户协议和隐私协议。</span>
        </view>
      </view>

      <view class="account-cancel-card account-cancel-risk">
        <view>
          <b class="uni-inline-bold">注销账号</b>
          <span class="uni-inline-text">注销后当前账号将不能继续下单。</span>
        </view>
        <view v-if="security && !security.canCancel" class="account-cancel-limit">
          <b class="uni-inline-bold">暂不可注销</b>
          <span class="uni-inline-text">{{ security.blockReason || '存在未完成订单或处理中售后。' }}</span>
          <span class="uni-inline-text">未完成订单 {{ security.uncompletedOrderCount }} 单；处理中售后 {{ security.processingAfterSaleCount }} 单。</span>
        </view>
        <button @click="openCancelPanel">申请注销账号</button>
      </view>
    </view>

    <view v-if="cancelPanelVisible" class="account-cancel-mask" @click="cancelPanelVisible = false">
      <view class="account-cancel-panel" @click.stop>
        <h3 class="uni-heading-3">确认注销账号</h3>
        <p class="uni-paragraph">当前账号注销后不能继续下单。</p>
        <view v-if="security && !security.canCancel" class="account-cancel-limit">
          <b class="uni-inline-bold">暂不可注销</b>
          <span class="uni-inline-text">{{ security.blockReason || '请先处理未完成订单和售后。' }}</span>
          <span class="uni-inline-text">未完成订单：{{ security.uncompletedOrderCount }}；处理中售后：{{ security.processingAfterSaleCount }}</span>
        </view>
        <view class="clear-confirm-actions">
          <button @click="cancelPanelVisible = false">再想想</button>
          <button class="uni-inline-bold danger" @click="confirmCancelAccount">仍要注销</button>
        </view>
      </view>
    </view>
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';

import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { cancelAccount, getAccountSecuritySummary, type UserAccountSecurityDTO } from '@/api/user';
import { logoutUser, navigateUser, showUserToast, useUserState } from '@/stores/userState';

const state = useUserState();
const cancelPanelVisible = ref(false);
const security = ref<UserAccountSecurityDTO | null>(null);

async function loadSecurity() {
    try {
        security.value = await getAccountSecuritySummary({}, { silent: true });
    } catch (error) {
        security.value = null;
        console.info('账号安全接口加载失败，页面仅展示当前登录态信息', error);
    }
}

function openCancelPanel() {
    cancelPanelVisible.value = true;
}

async function confirmCancelAccount() {
    try {
        await cancelAccount({});
        cancelPanelVisible.value = false;
        showUserToast('账号已注销');
        logoutUser();
        navigateUser('/pages/login/index', true);
    } catch (error) {
        console.info('注销账号失败', error);
        showUserToast(security.value?.blockReason || '当前账号暂不可注销', 'warn');
    }
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

onMounted(() => {
    void loadSecurity();
});
</script>

<style lang="scss" scoped>
.account-cancel-card {
  display: grid;
  gap: 16rpx;
  padding: 24rpx;
  background: #ffffff;
  border: 1rpx solid #f1d8cb;
  border-radius: 28rpx;
  box-shadow: 0 16rpx 36rpx rgba(126, 76, 49, 0.08);
}

.account-cancel-card > view:first-child .uni-inline-bold,
.account-cancel-card > view:first-child .uni-inline-text {
  display: block;
}

.account-cancel-card > view:first-child .uni-inline-bold {
  color: #172033;
  font-size: 28rpx;
  font-weight: 900;
}

.account-cancel-card > view:first-child .uni-inline-text {
  margin-top: 8rpx;
  color: #8c6a58;
  font-size: 26rpx;
  line-height: 1.45;
}

.account-cancel-card > button,
.account-cancel-card > :deep(uni-button) {
  min-height: 70rpx;
  color: #ffffff !important;
  background: #b42318 !important;
  border-radius: 999rpx;
  box-shadow: none;
  font-size: 26rpx;
  font-weight: 900;
}

.account-cancel-limit {
  display: grid;
  gap: 8rpx;
  padding: 18rpx;
  color: #b42318;
  background: #fff1e9;
  border-radius: 18rpx;
}

.account-cancel-limit .uni-inline-bold {
  color: #b42318;
  font-size: 26rpx;
}

.account-cancel-limit .uni-inline-text {
  margin-top: 0;
  color: #9a4636;
  font-size: 26rpx;
  line-height: 1.4;
}

.account-cancel-mask {
  position: fixed;
  inset: 0;
  z-index: 70;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: rgba(15, 23, 42, 0.42);
}

.account-cancel-panel {
  width: min(100vw, 390px);
  padding: 32rpx 28rpx calc(34rpx + env(safe-area-inset-bottom));
  background: #fffaf6;
  border-radius: 36rpx 36rpx 0 0;
  box-shadow: 0 -24rpx 56rpx rgba(15, 23, 42, 0.24);
}

.account-cancel-panel .uni-heading-3,
.account-cancel-panel .uni-paragraph {
  margin: 0;
}

.account-cancel-panel .uni-heading-3 {
  color: #172033;
  font-size: 34rpx;
  font-weight: 900;
}

.account-cancel-panel .uni-paragraph {
  margin-top: 12rpx;
  color: #8c6a58;
  font-size: 26rpx;
  line-height: 1.45;
}

.account-cancel-panel .account-cancel-limit {
  margin-top: 20rpx;
}

.clear-confirm-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16rpx;
  margin-top: 24rpx;
}

.clear-confirm-actions button,
.clear-confirm-actions :deep(uni-button) {
  min-height: 72rpx;
  color: #8c6a58 !important;
  background: #ffffff !important;
  border: 1rpx solid #ead8cd;
  border-radius: 999rpx;
  box-shadow: none;
  font-size: 26rpx;
  font-weight: 900;
}

.clear-confirm-actions button.danger,
.clear-confirm-actions :deep(uni-button.danger) {
  color: #ffffff !important;
  background: #b42318 !important;
  border-color: #b42318;
}
</style>
