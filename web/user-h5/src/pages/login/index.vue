<template>
  <view class="page shop-login-page shop-page" data-m-page="login">
    <view class="status-bar">
      <text>14:49</text>
      <text>▮▮▮ WiFi 80</text>
    </view>
    <view v-if="isSandbox" class="sandbox-environment-badge">Sandbox 模拟环境</view>
    <view class="shop-login-card">
      <h3 class="uni-heading-3">登录鲜选到家</h3>
      <p class="uni-paragraph">登录后可查看订单、售后、收藏和消息。</p>

      <label class="login-agreement-row" @click="state.agreementAccepted = !state.agreementAccepted">
        <view class="login-check" :class="{ checked: state.agreementAccepted }">{{ state.agreementAccepted ? '✓' : '' }}</view>
        <span class="uni-inline-text">我已阅读并同意《用户协议》和《隐私协议》</span>
      </label>

      <template v-if="isSandbox">
        <view class="sandbox-login-hint">Sandbox 登录别名：{{ sandboxAlias }}</view>
        <button class="uni-inline-bold login-main-btn" :disabled="submitting" @click="loginByWechat">Sandbox 模拟登录</button>
      </template>
      <template v-else>
        <input v-model="form.username" class="uni-inline-icon login-input" placeholder="请输入账号" />
        <input v-model="form.password" class="uni-inline-icon login-input" password placeholder="请输入密码" />
        <button class="uni-inline-bold login-main-btn" :disabled="submitting" @click="login">账号密码登录</button>
        <button class="uni-inline-bold wechat-login-btn" :disabled="submitting" @click="loginByWechat">微信快捷登录</button>
      </template>
      <button class="uni-inline-bold plain" @click="goHome">先逛逛</button>
    </view>

    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { reactive, ref } from 'vue';
import { wechatLogin } from '@/api/user';
import { loginUser, navigateUser, showUserToast, useUserState } from '@/stores/userState';
import { getLoginCode, resolveChannelMode } from '@/utils/channel-payment.mjs';

const state = useUserState();
const form = reactive({ username: '', password: '' });
const submitting = ref(false);
const channelMode = resolveChannelMode(import.meta.env.VITE_CHANNEL_MODE);
const isSandbox = channelMode === 'sandbox';
const sandboxAlias = String(import.meta.env.VITE_SANDBOX_LOGIN_ALIAS || 'buyer-a').trim() || 'buyer-a';

async function login() {
    if (!state.agreementAccepted) {
        showUserToast('请先勾选用户协议和隐私协议', 'warn');
        return;
    }
    if (submitting.value) return;
    submitting.value = true;
    try {
        await loginUser(form.username, form.password);
        navigateUser(state.afterLoginUrl || '/pages/home/index', true);
    } catch (error) {
        showUserToast(error instanceof Error ? error.message : '登录失败，请稍后重试', 'warn');
    } finally {
        submitting.value = false;
    }
}

async function loginByWechat() {
    if (!state.agreementAccepted || submitting.value) {
        if (!state.agreementAccepted) showUserToast('请先勾选用户协议和隐私协议', 'warn');
        return;
    }
    submitting.value = true;
    try {
        const code = await getLoginCode({
            mode: channelMode,
            sandboxAlias,
            requestWechatCode: () => new Promise<string>((resolve, reject) => {
                const loginApi = (uni as any).login;
                if (typeof loginApi !== 'function') return reject(new Error('当前环境不支持微信登录'));
                loginApi({
                    provider: 'weixin',
                    success: (result: { code?: string }) => {
                        if (result.code) {
                            resolve(result.code);
                            return;
                        }
                        reject(new Error('微信登录凭证为空'));
                    },
                    fail: reject
                });
            })
        });
        const loginResult = await wechatLogin(code);
        if (loginResult.accessToken) uni.setStorageSync('mall_user_h5_token', loginResult.accessToken);
        if (loginResult.refreshToken) uni.setStorageSync('mall_user_h5_refresh_token', loginResult.refreshToken);
        navigateUser(state.afterLoginUrl || '/pages/home/index', true);
    } catch (error) {
        showUserToast(error instanceof Error ? error.message : '微信登录失败，请稍后重试', 'warn');
    } finally {
        submitting.value = false;
    }
}

function goHome() {
    navigateUser('/pages/home/index', true);
}
</script>

<style lang="scss" scoped>
.shop-login-page {
  position: relative;
  min-height: 100vh;
  padding: 0 0 calc(180rpx + env(safe-area-inset-bottom));
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  overflow: hidden;
  background:
    linear-gradient(180deg, rgba(84, 42, 24, 0.38) 0%, rgba(84, 42, 24, 0.18) 30%, rgba(247, 241, 234, 0.62) 43%, #f7f1ea 100%),
    url("../../static/user-home/login-market.svg") center top / 100% 520rpx no-repeat,
    #f7f1ea;
}

.status-bar {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  height: 68rpx;
  padding: 0 48rpx;
  color: #ffffff;
  font-size: 30rpx;
  font-weight: 800;
}

.sandbox-environment-badge {
  position: fixed;
  top: 14rpx;
  right: 20rpx;
  z-index: 10;
  padding: 10rpx 18rpx;
  color: #ffffff;
  background: #b42318;
  border: 2rpx solid #ffffff;
  border-radius: 999rpx;
  box-shadow: 0 8rpx 20rpx rgba(180, 35, 24, 0.35);
  font-size: 24rpx;
  font-weight: 900;
}

.shop-login-card {
  position: relative;
  z-index: 2;
  display: grid;
  width: min(652rpx, calc(100% - 96rpx));
  gap: 0;
  margin: 436rpx auto 0;
  padding: 44rpx 36rpx 36rpx;
  text-align: center;
  background: rgba(255, 255, 255, 0.96);
  border: 1rpx solid rgba(255, 255, 255, 0.72);
  border-radius: 40rpx;
  box-shadow: 0 36rpx 76rpx rgba(126, 76, 49, 0.18);
  backdrop-filter: blur(12rpx);
}

.shop-login-card::before {
  display: inline-flex;
  align-items: center;
  justify-self: center;
  min-height: 52rpx;
  margin-bottom: 24rpx;
  padding: 0 20rpx;
  color: #d94b34;
  content: "鲜选到家";
  background: #fff3ea;
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
}

.shop-login-card .uni-heading-3,
.shop-login-card .uni-paragraph {
  margin: 0;
}

.shop-login-card .uni-heading-3 {
  margin-bottom: 14rpx;
  color: #172033;
  font-size: 48rpx;
  font-weight: 900;
  line-height: 1.15;
  text-align: center;
}

.shop-login-card .uni-paragraph {
  margin-bottom: 36rpx;
  color: #7b4a32;
  font-size: 26rpx;
  line-height: 1.45;
  text-align: center;
}

.login-agreement-row {
  display: grid;
  grid-template-columns: 36rpx minmax(0, 1fr);
  column-gap: 16rpx;
  align-items: center;
  margin: 0 0 36rpx;
  padding: 20rpx 22rpx;
  color: #172033;
  background: #fffaf6;
  border-radius: 24rpx;
  font-size: 26rpx;
  font-weight: 900;
  line-height: 1.35;
  text-align: left;
}

.login-check {
  display: grid;
  width: 38rpx;
  height: 38rpx;
  place-items: center;
  color: #ffffff;
  background: #ffffff;
  border: 2rpx solid #e6d4c9;
  border-radius: 50%;
  font-size: 25rpx;
  font-weight: 900;
}

.login-check.checked {
  background: #e85d3f;
  border-color: #e85d3f;
}

.sandbox-login-hint {
  margin: 0 0 18rpx;
  padding: 20rpx 22rpx;
  color: #8a391a;
  background: #fff0e8;
  border: 1rpx solid #f0b899;
  border-radius: 18rpx;
  font-size: 26rpx;
  font-weight: 800;
  text-align: left;
}

.login-main-btn,
.wechat-login-btn,
.shop-login-card .plain {
  width: 100%;
  min-height: 92rpx;
  border: 0;
  border-radius: 999rpx;
  font-size: 30rpx;
  font-weight: 900;
  line-height: 1;
}

.wechat-login-btn {
  margin-top: 18rpx;
  color: #1aad19 !important;
  background: #effbed !important;
  box-shadow: none;
}

.login-main-btn {
  display: flex !important;
  align-items: center;
  justify-content: center;
  color: #ffffff !important;
  background: linear-gradient(135deg, #e85d3f, #f28a42) !important;
  box-shadow: 0 20rpx 44rpx rgba(232, 93, 63, 0.22);
}

.login-input {
  width: 100%;
  min-height: 84rpx;
  margin-bottom: 18rpx;
  padding: 0 24rpx;
  box-sizing: border-box;
  color: #172033;
  background: #fffaf6;
  border: 1rpx solid #e6d4c9;
  border-radius: 18rpx;
  font-size: 28rpx;
  text-align: left;
}

.shop-login-card .plain {
  margin-top: 20rpx;
  color: #c2412d !important;
  background: #fff0e8 !important;
  box-shadow: none;
}
</style>
