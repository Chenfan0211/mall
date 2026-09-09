<template>
  <view class="pay-page shop-page" data-m-page="pay">
    <view class="pay-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goBack">‹</button>
        <b class="uni-inline-bold">订单支付</b>
        <span class="uni-inline-text">{{ countdownText }}</span>
      </view>
      <view class="pay-title-block">
        <b class="uni-inline-bold">{{ isSandbox ? 'Sandbox 模拟支付' : '微信支付' }}</b>
        <span class="uni-inline-text">订单号 {{ order?.orderNo || '订单加载中' }}</span>
      </view>
    </view>

    <view class="pay-body">
      <view class="pay-card pay-amount-card">
        <span class="uni-inline-text">微信支付金额</span>
        <b class="uni-inline-bold">¥{{ amount }}</b>
      </view>

      <view v-if="paymentGate.state === 'confirming'" class="pay-processing-card">
        <b class="uni-inline-bold">库存确认中</b>
        <span class="uni-inline-text">{{ paymentGate.message }}</span>
      </view>

      <view v-else-if="paymentGate.state === 'failed'" class="pay-fail-tip">
        {{ paymentGate.message }}
      </view>

      <view v-if="processing" class="pay-processing-card">
        <b class="uni-inline-bold">支付处理中</b>
        <span class="uni-inline-text">正在确认支付结果，请稍后查看订单状态。</span>
      </view>

      <view v-if="payFailed" class="pay-fail-tip">支付未完成，订单仍保留在待支付状态。</view>

      <view v-if="isSandbox" class="sandbox-payment-tip">
        <b class="uni-inline-bold">Sandbox 模拟环境</b>
        <span class="uni-inline-text">确认后不发生真实扣款，支付结果以服务端二次查询为准。</span>
      </view>

      <view v-else-if="prodPaymentDisabled" class="pay-fail-tip">真实支付渠道未启用</view>

      <view v-if="state.station.status !== 1" class="station-abnormal-card">
        <b class="uni-inline-bold">自提点状态异常</b>
        <span class="uni-inline-text">{{ state.station.abnormalReason || '支付前请确认自提点仍可用。' }}</span>
      </view>

      <view class="pay-card">
        <h3 class="uni-heading-3">支付方式</h3>
        <view class="pay-method active">
          <view><i class="uni-inline-icon">微</i>微信支付</view>
          <span class="uni-inline-text" aria-label="已选择微信支付"></span>
        </view>
      </view>
    </view>

    <view class="pay-bottom">
      <view>
        <span class="uni-inline-text">应付金额</span>
        <b class="uni-inline-bold">¥{{ amount }}</b>
      </view>
      <button
        class="uni-inline-bold pay-submit"
        :disabled="!paymentGate.canPay || processing || prodPaymentDisabled"
        @click="createPay"
      >{{ processing ? '支付处理中' : paymentActionText }}</button>
    </view>

    <UserToast />
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';

import UserToast from '@/components/UserToast.vue';
import {
    confirmSandboxPayment,
    createWechatPrepay,
    getOrder,
    queryWechatPaymentTrade,
    type UserOrderDTO
} from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';
import { resolveChannelMode, runPaymentFlow } from '@/utils/channel-payment.mjs';
import { inventoryPaymentGate, shouldRefreshInventoryPayment } from '@/utils/inventory-payment-gate';
import { currentRouteQuery } from '@/utils/routeQuery';

const state = useUserState();
const order = ref<UserOrderDTO>();
const amountFromQuery = ref('');
const leftSeconds = ref(15 * 60);
const processing = ref(false);
const payFailed = ref(false);
const channelMode = resolveChannelMode(import.meta.env.VITE_CHANNEL_MODE);
const isSandbox = channelMode === 'sandbox';
const paymentEnabled = String(import.meta.env.VITE_PAYMENT_ENABLED || '').trim().toLowerCase() === 'true';
const prodPaymentDisabled = channelMode === 'prod' && !paymentEnabled;
let timer: ReturnType<typeof setInterval> | undefined;
let inventoryTimer: ReturnType<typeof setInterval> | undefined;

const amount = computed(() => order.value?.payAmount || amountFromQuery.value || '0.00');
const paymentGate = computed(() => inventoryPaymentGate(order.value));
const paymentActionText = computed(() => {
    if (prodPaymentDisabled) return '真实支付渠道未启用';
    return isSandbox ? '确认模拟支付' : paymentGate.value.actionText;
});
const countdownText = computed(() => {
    const minutes = Math.floor(leftSeconds.value / 60).toString().padStart(2, '0');
    const seconds = (leftSeconds.value % 60).toString().padStart(2, '0');
    return `${minutes}:${seconds}`;
});

async function loadOrder() {
    const query = currentRouteQuery();
    const id = Number(query.orderId || query.id || 0);
    amountFromQuery.value = query.amount || '';
    if (!id) {
        order.value = undefined;
        return;
    }
    try {
        order.value = await getOrder(id, { silent: true });
    } catch {
        order.value = undefined;
    }
}

async function createPay() {
    payFailed.value = false;
    await loadOrder();
    if (!order.value) {
        payFailed.value = true;
        showUserToast('订单数据加载失败，暂不能支付', 'warn');
        return;
    }
    if (!paymentGate.value.canPay) {
        showUserToast(paymentGate.value.message, 'warn');
        return;
    }
    if (prodPaymentDisabled) {
        showUserToast('真实支付渠道未启用', 'warn');
        return;
    }
    processing.value = true;
    try {
        const idempotentKey = `user_h5_pay_${order.value.id}_${Date.now()}`;
        const result = await runPaymentFlow({
            mode: channelMode,
            paymentEnabled,
            orderId: order.value.id,
            idempotentKey,
            createPrepay: createWechatPrepay,
            confirmSandbox: async (orderId, payNo, key) => {
                await requestSandboxConfirmation();
                await confirmSandboxPayment(orderId, payNo, key);
            },
            requestPayment: async (prepay) => {
                const requestPayment = (uni as any).requestPayment;
                if (typeof requestPayment !== 'function') {
                    throw new Error('当前环境不支持微信支付，请在微信小程序中完成支付');
                }
                await new Promise<void>((resolve, reject) => requestPayment({
                    provider: 'wxpay',
                    timeStamp: prepay.timeStamp,
                    nonceStr: prepay.nonceStr,
                    package: prepay.packageValue,
                    signType: prepay.signType,
                    paySign: prepay.paySign,
                    success: resolve,
                    fail: reject
                }));
            },
            queryPayment: (orderId, payNo) => queryWechatPaymentTrade(orderId, payNo, { silent: true }),
            queryOrder: async (orderId) => {
                const latestOrder = await getOrder(orderId, { silent: true });
                order.value = latestOrder;
                return latestOrder;
            }
        });
        if (result.status === 'success') {
            finish('success', result.payNo);
        } else {
            processing.value = false;
            payFailed.value = true;
            showUserToast(result.status === 'disabled' ? result.message : '支付结果仍在确认，请稍后查看订单', 'warn');
        }
    } catch {
        await loadOrder();
        processing.value = false;
        payFailed.value = true;
        showUserToast('支付接口暂不可用，请稍后重试', 'warn');
    }
}

function requestSandboxConfirmation() {
    return new Promise<void>((resolve, reject) => {
        uni.showModal({
            title: '确认模拟支付',
            content: 'Sandbox 模拟环境不发生真实扣款，是否确认完成模拟支付？',
            confirmText: '确认支付',
            success: (result) => result.confirm ? resolve() : reject(new Error('已取消模拟支付')),
            fail: reject
        });
    });
}

function finish(status: string, payNo: string) {
    navigateUser(
        `/pages/payment/result?status=${status}&amount=${amount.value}&orderId=${order.value?.id || ''}`
        + `&payNo=${encodeURIComponent(payNo)}`,
        true
    );
}

function goBack() {
    uni.navigateBack({
        fail() {
            navigateUser('/pages/checkout/index', true);
        }
    });
}

onMounted(() => {
    void loadOrder();
    inventoryTimer = setInterval(() => {
        if (shouldRefreshInventoryPayment(order.value)) {
            void loadOrder();
        }
    }, 1500);
    timer = setInterval(() => {
        leftSeconds.value = Math.max(0, leftSeconds.value - 1);
        if (leftSeconds.value === 0 && timer) {
            clearInterval(timer);
        }
    }, 1000);
});

onUnmounted(() => {
    if (timer) {
        clearInterval(timer);
    }
    if (inventoryTimer) {
        clearInterval(inventoryTimer);
    }
});
</script>

<style lang="scss" scoped>
.pay-page {
  min-height: 100vh;
  padding-bottom: 224rpx;
  background:
    radial-gradient(circle at 88% 4%, rgba(255, 213, 166, 0.78), transparent 25%),
    linear-gradient(180deg, #172033 0%, #25304a 340rpx, #f7f1ea 342rpx, #f7f1ea 100%);
}

.pay-head {
  padding: 88rpx 28rpx 36rpx;
  color: #ffffff;
  background: transparent;
  border-radius: 0;
}

.order-nav,
.pay-method,
.pay-bottom {
  display: flex;
  align-items: center;
}

.order-nav {
  justify-content: space-between;
  height: 58rpx;
  margin-bottom: 36rpx;
}

.order-back {
  width: 58rpx;
  min-width: 58rpx;
  height: 58rpx;
  min-height: 58rpx;
  padding: 0;
  color: #172033 !important;
  background: rgba(255, 255, 255, 0.94) !important;
  border-radius: 50% !important;
  box-shadow: none;
  font-size: 46rpx;
  line-height: 50rpx;
}

.order-nav .uni-inline-bold {
  font-size: 34rpx;
  font-weight: 900;
}

.order-nav .uni-inline-text {
  padding: 8rpx 14rpx;
  color: #ffffff;
  background: rgba(255, 255, 255, 0.16);
  border-radius: 999rpx;
  font-size: 25rpx;
  font-weight: 900;
}

.pay-title-block {
  margin-top: 0;
}

.pay-title-block .uni-inline-bold,
.pay-title-block .uni-inline-text {
  display: block;
}

.pay-title-block .uni-inline-bold {
  font-size: 50rpx;
  font-weight: 900;
  line-height: 1.1;
}

.pay-title-block .uni-inline-text {
  margin-top: 12rpx;
  font-size: 26rpx;
  opacity: 0.88;
}

.pay-body {
  display: grid;
  gap: 24rpx;
  padding: 0 24rpx;
}

.pay-card,
.pay-processing-card,
.pay-fail-tip,
.sandbox-payment-tip,
.station-abnormal-card {
  margin-bottom: 0;
  padding: 30rpx;
  background: rgba(255, 255, 255, 0.96);
  border: 1rpx solid #f0dfd6;
  border-radius: 44rpx;
  box-shadow: 0 32rpx 60rpx rgba(23, 32, 51, 0.1);
}

.pay-amount-card {
  text-align: center;
}

.pay-amount-card .uni-inline-text,
.pay-amount-card .uni-inline-bold {
  display: block;
}

.pay-amount-card .uni-inline-text {
  color: #8c6a58;
  font-size: 26rpx;
  font-weight: 800;
}

.pay-amount-card .uni-inline-bold {
  margin-top: 14rpx;
  color: #f20d0d;
  font-size: 66rpx;
  font-weight: 900;
  line-height: 1;
}

.pay-processing-card,
.sandbox-payment-tip,
.pay-fail-tip,
.station-abnormal-card {
  color: #7b5f51;
  background: #fff7f1;
}

.pay-processing-card .uni-inline-bold,
.sandbox-payment-tip .uni-inline-bold,
.station-abnormal-card .uni-inline-bold {
  display: block;
  color: #172033;
  font-size: 28rpx;
}

.pay-processing-card .uni-inline-text,
.sandbox-payment-tip .uni-inline-text,
.station-abnormal-card .uni-inline-text {
  display: block;
  margin-top: 8rpx;
  font-size: 26rpx;
}

.sandbox-payment-tip {
  color: #8a391a;
  background: #fff0e8;
  border-color: #f0b899;
}

.pay-fail-tip,
.station-abnormal-card {
  color: #b42318;
  background: #fff1e9;
}

.pay-card .uni-heading-3 {
  margin: 0 0 18rpx;
  color: #172033;
  font-size: 30rpx;
  font-weight: 900;
}

.pay-method {
  justify-content: space-between;
  gap: 24rpx;
  min-height: 98rpx;
  padding: 0;
  background: transparent;
  border: 0;
  border-bottom: 1rpx solid #f4e2d8;
  border-radius: 0;
  color: #172033;
  font-size: 28rpx;
  font-weight: 900;
}

.pay-method:last-child {
  border-bottom: 0;
}

.pay-method div {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.pay-method .uni-inline-icon {
  display: grid;
  width: 72rpx;
  height: 72rpx;
  margin-right: 0;
  color: #d94b34;
  background: #fff0e8;
  border-radius: 28rpx;
  font-style: normal;
  place-items: center;
}

.pay-method .uni-inline-text {
  position: relative;
  width: 36rpx;
  height: 36rpx;
  overflow: hidden;
  color: transparent;
  border: 4rpx solid #d94b34;
  border-radius: 50%;
  font-size: 0;
}

.pay-method .uni-inline-text::after {
  position: absolute;
  inset: 6rpx;
  background: #d94b34;
  border-radius: 50%;
  content: "";
}

.pay-bottom {
  position: fixed;
  left: 50%;
  right: auto;
  bottom: 0;
  z-index: 20;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(160px, 58%);
  align-items: center;
  gap: 20rpx;
  width: min(100%, 390px);
  max-width: 390px;
  min-height: calc(132rpx + env(safe-area-inset-bottom));
  margin: 0 auto;
  padding: 20rpx 28rpx calc(28rpx + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.96);
  border-top: 0;
  box-shadow: 0 -14rpx 30rpx rgba(23, 32, 51, 0.12);
  transform: translateX(-50%);
}

.pay-bottom .uni-inline-text,
.pay-bottom .uni-inline-bold {
  display: block;
}

.pay-bottom .uni-inline-text {
  color: #8c6a58;
  font-size: 25rpx;
}

.pay-bottom .uni-inline-bold {
  margin-top: 4rpx;
  color: #f20d0d;
  font-size: 38rpx;
  font-weight: 900;
}

.pay-bottom .pay-submit {
  width: 100%;
  max-width: 100%;
  min-width: 0;
  min-height: 76rpx;
  margin: 0;
  border-radius: 36rpx !important;
  background: linear-gradient(135deg, #d94b34, #f28a42) !important;
  box-shadow: 0 20rpx 36rpx rgba(217, 75, 52, 0.22);
  font-size: min(30rpx, 16px);
  white-space: nowrap;
}

.pay-bottom .pay-submit[disabled] {
  color: #8b817b !important;
  background: #eee3dc !important;
  box-shadow: none;
}
</style>
