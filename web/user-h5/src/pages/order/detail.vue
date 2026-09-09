<template>
  <view class="order-detail-page shop-page" data-m-page="orderDetail">
    <template v-if="order">
      <view class="order-detail-hero">
        <view class="order-hero-img" :style="backgroundImageStyle('/static/user-home/shop-home.jpg')" />
        <view class="order-hero-mask"></view>
        <view class="order-detail-nav">
          <button class="uni-inline-bold order-detail-back" @click="goOrder">‹</button>
          <b class="uni-inline-bold">订单详情</b>
          <span class="uni-inline-text">{{ order.tradeStatus === orderTrade.WAIT_PAY ? statusText('trade', orderTrade.WAIT_PAY) : '详情' }}</span>
        </view>
        <view class="order-detail-status">
          <span class="uni-inline-text order-status" :class="statusClass">{{ orderStatusTitle }}</span>
          <h2 class="uni-heading-2">{{ orderStatusTitle }}</h2>
          <p class="uni-paragraph">{{ orderStatusDesc }}</p>
          <view v-if="paymentGate.state === 'confirming'" class="pay-countdown">库存确认中，确认成功后即可支付</view>
          <view v-else-if="paymentGate.state === 'ready'" class="pay-countdown">剩余支付时间 15:00</view>
        </view>
      </view>

      <view class="order-detail-body">
        <view class="order-info-card order-detail-pickup-card">
          <h3 class="uni-heading-3">提货信息</h3>
          <view class="pickup-info-plain">
            <b class="uni-inline-bold">{{ order.stationName }}</b>
            <span class="uni-inline-text">{{ state.station.address }}</span>
            <span class="uni-inline-text">提货时间：{{ order.items[0]?.expectedPickupDate || state.station.deliveryTime || '待定' }}</span>
            <span class="uni-inline-text">提货人：{{ order.pickupName }} {{ order.pickupMobile }}</span>
          </view>
        </view>

        <view class="order-info-card">
          <h3 class="uni-heading-3">订单信息</h3>
          <view class="detail-field">
            <span class="uni-inline-text">订单号</span>
            <b class="uni-inline-bold">{{ order.orderNo }}</b>
          </view>
          <view class="detail-field">
            <span class="uni-inline-text">自提点</span>
            <b class="uni-inline-bold">{{ order.stationName }}</b>
          </view>
          <view class="detail-field">
            <span class="uni-inline-text">提货人</span>
            <b class="uni-inline-bold">{{ order.pickupName }} {{ order.pickupMobile }}</b>
          </view>
          <view class="detail-field">
            <span class="uni-inline-text">下单时间</span>
            <b class="uni-inline-bold">{{ order.createTime }}</b>
          </view>
          <view v-if="order.remark" class="detail-field">
            <span class="uni-inline-text">订单备注</span>
            <b class="uni-inline-bold">{{ order.remark }}</b>
          </view>
        </view>

        <view class="order-info-card">
          <h3 class="uni-heading-3">商品信息</h3>
          <view v-for="item in order.items" :key="item.id" class="detail-product">
            <view class="order-thumb" :style="backgroundImageStyle(orderItemImage(item))" />
            <view class="order-product-main">
              <view class="order-product-date-row">预计提货日：<span class="uni-inline-text">{{ item.expectedPickupDate || '待定' }}</span></view>
              <h4 class="uni-heading-4">{{ item.productName }}</h4>
              <p class="uni-paragraph">{{ item.skuName }}</p>
              <view class="detail-price-line">
                <span class="uni-inline-text order-product-price-qty"><b class="uni-inline-bold">¥{{ lineAmount(item) }}</b><em class="uni-inline-emphasis">x{{ item.qty }}</em></span>
                <span class="uni-inline-text order-product-actions">
                  <button v-if="item.fulfillStatus === orderFulfillment.WAIT_PICKUP" @click="confirmReceive(item.id)">确认收货</button>
                  <button v-if="canReviewOrder" @click="goReview">评价</button>
                  <button v-if="canAfterSaleOrder" @click="goAfterSale">申请售后</button>
                </span>
              </view>
            </view>
          </view>
        </view>

        <view class="order-info-card">
          <h3 class="uni-heading-3">履约进度</h3>
          <view v-for="item in order.timeline" :key="`${item.title}-${item.time}`" class="timeline-row">
            <view class="dot"></view>
            <view>
              <b class="uni-inline-bold">{{ item.title }}</b>
              <span class="uni-inline-text">{{ item.content }}</span>
              <em class="uni-inline-emphasis">{{ item.time }}</em>
            </view>
          </view>
        </view>

        <view class="order-info-card">
          <h3 class="uni-heading-3">金额信息</h3>
          <view class="detail-field">
            <span class="uni-inline-text">商品金额</span>
            <b class="uni-inline-bold">¥{{ order.totalAmount }}</b>
          </view>
          <view class="detail-field total">
            <span class="uni-inline-text">实付金额</span>
            <b class="uni-inline-bold">¥{{ order.payAmount }}</b>
          </view>
        </view>
      </view>

      <view class="detail-action-row">
        <button @click="copyOrderNo">复制订单号</button>
        <button
          v-if="order.tradeStatus === orderTrade.WAIT_PAY"
          class="uni-inline-bold primary"
          :disabled="!paymentGate.canPay"
          @click="goPay"
        >{{ paymentGate.actionText }}</button>
        <button v-else-if="pendingItem" class="uni-inline-bold primary" @click="confirmReceive(pendingItem.id)">确认收货</button>
        <button v-else-if="canReviewOrder" class="uni-inline-bold primary" @click="goReview">去评价</button>
        <button v-else @click="contactStation">联系自提点</button>
      </view>
    </template>

    <EmptyActionCard
      v-else
      title="未找到订单"
      sub="订单可能已同步到后台，请回订单列表刷新。"
      icon="单"
      button-text="返回订单"
      @action="goOrder"
    />

    <ConfirmDialog
      :visible="confirmVisible"
      title="确认收货"
      content="确认已从自提点拿到该商品？全部商品行确认后订单才会完成。"
      confirm-text="确认收货"
      @cancel="confirmVisible = false"
      @confirm="finishReceive"
    />
    <UserToast />
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue';

import ConfirmDialog from '@/components/ConfirmDialog.vue';
import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserToast from '@/components/UserToast.vue';
import {
    confirmOrderReceipt,
    getOrder,
    listFulfillmentTracks,
    pageOrderItems,
    type UserOrderDTO,
    type UserOrderItemDTO,
    type UserTrackDTO
} from '@/api/user';
import { STATUS_CODES } from '@/generated/status-contracts';
import { navigateUser, showUserToast, statusText, useUserState } from '@/stores/userState';
import { fallbackProductImages } from '@/utils/userFallbackData';
import { inventoryPaymentGate, shouldRefreshInventoryPayment } from '@/utils/inventory-payment-gate';
import { currentRouteQuery } from '@/utils/routeQuery';

const orderTrade = STATUS_CODES.ORDER_TRADE;
const orderFulfillment = STATUS_CODES.ORDER_FULFILLMENT;
const state = useUserState();
const order = ref<(UserOrderDTO & { stationName?: string; items: UserOrderItemDTO[]; timeline: Array<{ title: string; content: string; time?: string }> })>();
const confirmVisible = ref(false);
let inventoryRefreshTimer: ReturnType<typeof setInterval> | undefined;
const currentAfterSaleStatus = computed(() =>
    order.value?.items.find((item) => Number(item.afterSaleStatus) > 0)?.afterSaleStatus
);
const paymentGate = computed(() => inventoryPaymentGate(order.value));

const orderStatusTitle = computed(() => {
    if (!order.value) {
        return '订单状态待同步';
    }
    if (paymentGate.value.state === 'failed') {
        return '库存不足，订单已关闭';
    }
    if (paymentGate.value.state === 'confirming') {
        return '库存确认中';
    }
    if (order.value.tradeStatus === orderTrade.WAIT_PAY) {
        return statusText('trade', orderTrade.WAIT_PAY);
    }
    if (order.value.tradeStatus === orderTrade.CANCELLED) {
        return statusText('trade', orderTrade.CANCELLED);
    }
    if (currentAfterSaleStatus.value !== undefined) {
        return statusText('afterSale', currentAfterSaleStatus.value);
    }
    return statusText('fulfill', order.value.fulfillStatus);
});
const orderStatusDesc = computed(() => {
    if (!order.value) {
        return '';
    }
    if (paymentGate.value.state === 'failed' || paymentGate.value.state === 'confirming') {
        return paymentGate.value.message;
    }
    if (order.value.tradeStatus === orderTrade.WAIT_PAY) {
        return '请尽快完成支付，超时后库存会释放。';
    }
    if (order.value.fulfillStatus === orderFulfillment.WAIT_PICKUP) {
        return '商品已到自提点，请凭手机号到店提货。';
    }
    if (order.value.fulfillStatus === orderFulfillment.PICKED) {
        return '订单已完成，可评价或申请售后。';
    }
    return '订单正在履约中，请关注履约进度。';
});
const statusClass = computed(() => {
    if (!order.value) {
        return 'preparing';
    }
    if (paymentGate.value.state === 'failed') {
        return 'rejected';
    }
    if (order.value.tradeStatus === orderTrade.WAIT_PAY) {
        return 'unpaid';
    }
    if (order.value.tradeStatus === orderTrade.CANCELLED || currentAfterSaleStatus.value !== undefined) {
        return 'rejected';
    }
    if (order.value.fulfillStatus === orderFulfillment.WAIT_PICKUP) {
        return 'pickup';
    }
    if (order.value.fulfillStatus === orderFulfillment.PICKED) {
        return 'done';
    }
    return 'preparing';
});
const canReviewOrder = computed(() => order.value?.tradeStatus === orderTrade.COMPLETED && order.value?.fulfillStatus === orderFulfillment.PICKED);
const canAfterSaleOrder = computed(() => order.value?.tradeStatus === orderTrade.COMPLETED && order.value?.fulfillStatus === orderFulfillment.PICKED);

async function loadOrder() {
    const query = currentRouteQuery();
    const id = Number(query.id || query.orderId || 0);
    if (!id) {
        order.value = undefined;
        return;
    }
    try {
        const [currentOrder, itemsPage, tracks] = await Promise.all([
            getOrder(id, { silent: true }),
            pageOrderItems({ pageNum: 1, pageSize: 200 }),
            listFulfillmentTracks(id, {})
        ]);
        if (!currentOrder) {
            order.value = undefined;
            return;
        }
        const station = state.stations.find((item) => Number(item.id) === Number(currentOrder.stationId));
        order.value = {
            ...currentOrder,
            stationName: station?.name || `自提点 ${currentOrder.stationId}`,
            items: (itemsPage?.list || []).filter((item) => Number(item.orderId) === id),
            timeline: normalizeTracks(tracks || [])
        };
    } catch {
        order.value = undefined;
    }
}

async function refreshInventoryStatus() {
    if (!order.value || !shouldRefreshInventoryPayment(order.value)) {
        return;
    }
    try {
        const latest = await getOrder(order.value.id, { silent: true });
        order.value = { ...order.value, ...latest };
    } catch {
        // 保留当前订单快照，下次轮询继续查询，避免网络抖动误放行支付。
    }
}

function normalizeTracks(rows: UserTrackDTO[]) {
    return rows.map((item) => ({
        title: item.title,
        content: item.content,
        time: item.createTime
    }));
}

function lineAmount(item: UserOrderItemDTO) {
    return (Number(item.salePrice || 0) * Number(item.qty || 1)).toFixed(2);
}

function orderItemImage(item: UserOrderItemDTO) {
    return item.mainImageUrl || fallbackProductImages[0];
}

function backgroundImageStyle(url?: string) {
    return {
        backgroundImage: `url("${url || fallbackProductImages[0]}")`
    };
}

function copyOrderNo() {
    if (!order.value) {
        return;
    }
    uni.setClipboardData({
        data: order.value.orderNo,
        success() {
            showUserToast('订单号已复制');
        }
    });
}

function goPay() {
    if (!order.value) {
        return;
    }
    if (!paymentGate.value.canPay) {
        showUserToast(paymentGate.value.message, 'warn');
        return;
    }
    navigateUser(`/pages/payment/index?orderId=${order.value.id}`);
}

const pendingItem = computed(() => order.value?.items.find((item) => item.fulfillStatus === orderFulfillment.WAIT_PICKUP));

function confirmReceive(itemId?: number) {
    if (!itemId) return;
    pendingItemId.value = itemId;
    confirmVisible.value = true;
}

const pendingItemId = ref<number>();

async function finishReceive() {
    confirmVisible.value = false;
    if (!order.value) {
        return;
    }
    try {
        if (!pendingItemId.value) return;
        await confirmOrderReceipt(order.value.id, pendingItemId.value, {});
        showUserToast('已确认收货');
        await loadOrder();
    } catch {
        showUserToast('确认收货失败，请稍后重试', 'warn');
    }
}

function goReview() {
    if (order.value) {
        navigateUser(`/pages/order/review?id=${order.value.id}`);
    }
}

function goAfterSale() {
    if (order.value) {
        navigateUser(`/pages/aftersale/apply?orderId=${order.value.id}`);
    }
}

function contactStation() {
    showUserToast('已复制自提点电话，可在真实小程序唤起拨号');
}

function goOrder() {
    navigateUser('/pages/order/index', true);
}

onMounted(() => {
    void loadOrder();
    inventoryRefreshTimer = setInterval(() => void refreshInventoryStatus(), 1500);
});

onUnmounted(() => {
    if (inventoryRefreshTimer) {
        clearInterval(inventoryRefreshTimer);
    }
});
</script>

<style lang="scss" scoped>
.order-detail-page {
  min-height: 100vh;
  padding-bottom: 176rpx;
  background: $c-bg;
}

.order-detail-hero {
  position: relative;
  min-height: 356rpx;
  overflow: hidden;
  color: #ffffff;
  background: $c-text;
  border-radius: 0;
}

.order-hero-img,
.order-hero-mask {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}

.order-hero-img {
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.order-hero-mask {
  background:
    linear-gradient(180deg, rgba(23, 32, 51, 0.62), rgba(217, 75, 52, 0.82)),
    radial-gradient(circle at 90% 15%, rgba(255, 210, 165, 0.45), transparent 26%);
}

.order-detail-nav,
.order-detail-status,
.detail-field,
.detail-product,
.detail-price-line,
.order-product-actions,
.timeline-row,
.detail-action-row,
.pickup-info-plain {
  display: flex;
  align-items: center;
}

.order-detail-nav {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 72rpx minmax(0, 1fr) minmax(128rpx, auto);
  justify-content: initial;
  gap: 16rpx;
  height: auto;
  padding: 88rpx 28rpx 0;
}

.order-detail-back {
  width: 60rpx;
  min-width: 60rpx;
  height: 60rpx;
  min-height: 60rpx;
  padding: 0;
  color: $c-primary-deep !important;
  background: rgba(255, 255, 255, 0.9) !important;
  border-radius: 50% !important;
  box-shadow: none;
  font-size: 46rpx;
  line-height: 50rpx;
}

.order-detail-nav .uni-inline-bold {
  min-width: 0;
  text-align: center;
  font-size: 34rpx;
  font-weight: 900;
}

.order-detail-nav .uni-inline-text {
  justify-self: end;
  max-width: 208rpx;
  padding: 8rpx 16rpx;
  overflow: hidden;
  background: rgba(255, 255, 255, 0.18);
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
  opacity: 1;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-detail-status {
  position: relative;
  left: auto;
  right: auto;
  bottom: auto;
  z-index: 1;
  align-items: flex-start;
  flex-direction: column;
  padding: 34rpx 32rpx 30rpx;
}

.order-status {
  min-height: 42rpx;
  padding: 0 16rpx;
  color: #ffffff;
  background: rgba(255, 255, 255, 0.18);
  border: 1rpx solid rgba(255, 255, 255, 0.28);
  border-radius: 999rpx;
  font-size: 25rpx;
  font-weight: 900;
  line-height: 42rpx;
}

.order-status.done {
  background: rgba(22, 163, 74, 0.82);
}

.order-status.rejected {
  background: rgba(180, 35, 24, 0.82);
}

.order-detail-status .uni-heading-2 {
  margin: 14rpx 0 0;
  font-size: 40rpx;
  font-weight: 900;
  line-height: 1.12;
}

.order-detail-status .uni-paragraph {
  margin: 10rpx 0 0;
  font-size: 26rpx;
  line-height: 1.45;
  opacity: 0.9;
}

.pay-countdown {
  margin-top: 14rpx;
  padding: 8rpx 14rpx;
  background: rgba(255, 255, 255, 0.18);
  border-radius: 999rpx;
  font-size: 25rpx;
  font-weight: 900;
}

.order-detail-body {
  display: grid;
  gap: 16rpx;
  padding: 18rpx 24rpx 0;
}

.order-info-card {
  margin-bottom: 0;
  padding: 24rpx;
  background: #ffffff;
  border: 1rpx solid $c-line;
  border-radius: 28rpx;
  box-shadow: 0 12rpx 32rpx rgba(126, 76, 49, 0.07);
}

.order-info-card .uni-heading-3 {
  margin: 0 0 10rpx;
  color: $c-text;
  font-size: 30rpx;
  font-weight: 900;
}

.pickup-info-plain {
  align-items: flex-start;
  flex-direction: column;
  gap: 8rpx;
  margin-top: 14rpx;
  padding: 16rpx;
  background: #fff8f2;
  border-radius: 18rpx;
}

.pickup-info-plain .uni-inline-bold {
  color: $c-text;
  font-size: 28rpx;
  font-weight: 900;
}

.pickup-info-plain .uni-inline-text {
  color: $c-muted;
  font-size: 26rpx;
  line-height: 1.42;
}

.detail-field {
  justify-content: space-between;
  gap: 18rpx;
  padding: 14rpx 0;
  border-bottom: 1rpx solid #f2dfd4;
}

.detail-field:last-child {
  border-bottom: 0;
}

.detail-field .uni-inline-text {
  color: $c-muted;
  font-size: 26rpx;
}

.detail-field .uni-inline-bold {
  min-width: 0;
  color: $c-text;
  font-size: 25rpx;
  font-weight: 900;
  text-align: right;
}

.detail-field.total .uni-inline-bold {
  color: $c-price;
  font-size: 34rpx;
}

.detail-product {
  align-items: flex-start;
  gap: 16rpx;
  padding: 16rpx 0;
  border-bottom: 1rpx solid #f2dfd4;
}

.detail-product:last-child {
  border-bottom: 0;
}

.order-thumb {
  width: 96rpx;
  min-width: 96rpx;
  height: 96rpx;
  border-radius: 16rpx;
  background: #fff4eb;
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.order-product-main {
  min-width: 0;
  flex: 1;
}

.order-product-date-row {
  color: $c-muted;
  font-size: 26rpx;
}

.order-product-date-row .uni-inline-text {
  color: $c-primary;
  font-weight: 900;
}

.order-product-main .uni-heading-4,
.order-product-main .uni-paragraph {
  overflow: hidden;
  margin: 8rpx 0 0;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-product-main .uni-heading-4 {
  color: $c-text;
  font-size: 28rpx;
  font-weight: 900;
}

.order-product-main .uni-paragraph {
  color: $c-muted;
  font-size: 26rpx;
}

.detail-price-line {
  justify-content: space-between;
  gap: 12rpx;
  margin-top: 12rpx;
}

.order-product-price-qty .uni-inline-bold {
  color: $c-price;
  font-size: 28rpx;
}

.order-product-price-qty .uni-inline-emphasis {
  margin-left: 8rpx;
  color: $c-muted;
  font-style: normal;
  font-size: 25rpx;
}

.order-product-actions {
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 8rpx;
}

.order-product-actions button {
  min-height: 48rpx;
  padding: 0 14rpx;
  color: $c-primary !important;
  background: $c-primary-softer !important;
  border: 1rpx solid $c-primary-border;
  font-size: 26rpx;
  box-shadow: none;
}

.timeline-row {
  align-items: flex-start;
  gap: 14rpx;
  padding-top: 18rpx;
}

.dot {
  width: 18rpx;
  min-width: 18rpx;
  height: 18rpx;
  margin-top: 8rpx;
  background: $c-primary;
  border-radius: 50%;
}

.timeline-row .uni-inline-bold,
.timeline-row .uni-inline-text,
.timeline-row .uni-inline-emphasis {
  display: block;
}

.timeline-row .uni-inline-bold {
  color: $c-text;
  font-size: 26rpx;
}

.timeline-row .uni-inline-text,
.timeline-row .uni-inline-emphasis {
  margin-top: 6rpx;
  color: $c-muted;
  font-size: 25rpx;
  font-style: normal;
}

.detail-action-row {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  gap: 16rpx;
  width: 100%;
  max-width: 390px;
  min-height: 132rpx;
  margin: 0 auto;
  padding: 16rpx 24rpx 28rpx;
  background: rgba(255, 250, 247, 0.98);
  border-top: 1rpx solid $c-line;
  box-shadow: 0 -14rpx 30rpx rgba(23, 32, 51, 0.12);
  backdrop-filter: blur(10rpx);
}

.detail-action-row button {
  flex: 1;
  min-height: 76rpx;
  color: $c-primary !important;
  background: $c-primary-softer !important;
  border: 1rpx solid $c-primary-border;
  border-radius: 24rpx !important;
  font-size: 26rpx;
  box-shadow: none;
  font-weight: 900;
}

.detail-action-row button.primary {
  color: #ffffff !important;
  background: $c-primary !important;
}

.detail-action-row button.primary[disabled] {
  color: #8b817b !important;
  background: #eee3dc !important;
  border-color: #dfd1c8;
}
</style>
