<template>
  <view class="order-page shop-page" data-m-page="orders">
    <view class="order-list-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">我的订单</b>
        <span class="uni-inline-text">2026</span>
      </view>
      <view class="order-summary-card">
        <strong class="uni-strong-text">{{ orders.length }} 笔订单</strong>
        <view class="order-count-grid">
          <button @click="activeTab = 30"><b class="uni-inline-bold">{{ preparingCount }}</b>备货中</button>
          <button @click="activeTab = 40"><b class="uni-inline-bold">{{ afterSaleCount }}</b>售后</button>
          <button @click="activeTab = -1"><b class="uni-inline-bold">¥{{ orderTotalAmount }}</b>实付合计</button>
        </view>
      </view>
    </view>

    <view class="order-panel">
      <view class="order-search-row">
        <span class="uni-inline-text">⌕</span>
        <b class="uni-inline-bold">输入订单号 / 商品名称搜索</b>
      </view>
      <scroll-view class="order-tabs" scroll-x :show-scrollbar="false">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          :class="{ active: activeTab === tab.value }"
          @click="activeTab = tab.value"
        >
          {{ tab.label }}
        </button>
      </scroll-view>
      <view class="order-list">
        <view v-for="item in filteredOrders" :key="item.id" class="order-card">
          <view class="order-card-top">
            <view class="order-station">
              <b class="uni-inline-bold">{{ item.stationName || stationName(item.stationId) }}</b>
              <button class="uni-inline-bold order-no-copy" @click.stop="copyOrderNo(item.orderNo)">订单号：{{ item.orderNo }}</button>
            </view>
            <span class="uni-inline-text order-status" :class="statusClass(item)">{{ statusText(item) }}</span>
          </view>

          <view class="order-product-row" @click="openDetail(item.id)">
            <view class="order-product-preview">
              <view v-for="product in orderItems(item).slice(0, 3)" :key="product.id" class="order-thumb">
                <view class="order-thumb-img" :style="backgroundImageStyle(orderItemImage(product))" />
              </view>
            </view>
            <view class="order-product-main">
              <h4 class="uni-heading-4">{{ orderProductTitle(item) }}</h4>
              <p class="uni-paragraph">{{ orderProductSpec(item) }}</p>
            </view>
            <span class="uni-inline-text order-arrow">›</span>
          </view>

          <view class="order-meta-line">
            <span class="uni-inline-text">{{ item.createTime || '待同步时间' }}</span>
            <span class="uni-inline-text order-total">共 {{ orderQty(item) }} 件 <b class="uni-inline-bold">¥{{ item.payAmount || item.totalAmount || '0.00' }}</b></span>
          </view>

          <view class="order-card-actions">
            <view v-if="paymentGate(item).state === 'confirming'" class="pay-countdown">库存确认中，确认成功后即可支付</view>
            <view v-else-if="paymentGate(item).state === 'ready'" class="pay-countdown">剩余支付时间 15:00</view>
            <view class="order-action-buttons">
              <button @click="openDetail(item.id)">详情</button>
              <button
                v-if="item.tradeStatus === orderTrade.WAIT_PAY"
                class="uni-inline-bold primary"
                :disabled="!paymentGate(item).canPay"
                @click="openPay(item)"
              >{{ paymentGate(item).actionText }}</button>
              <button v-if="item.tradeStatus === orderTrade.WAIT_PAY" @click="cancelOrder(item.id)">取消订单</button>
              <button v-if="pendingItem(item)" class="uni-inline-bold primary" @click="confirmReceive(item.id, pendingItem(item)!.id)">确认收货</button>
              <button v-if="canReviewOrder(item)" @click="openReview(item.id)">评价</button>
            </view>
          </view>
        </view>

        <view v-if="filteredOrders.length === 0" class="order-empty">
          <b class="uni-inline-bold">暂无订单</b>
          <span class="uni-inline-text">近 6 个月内还没有下单记录，可以先去首页看看今天可提的商品。</span>
          <button @click="goHome">去首页逛逛</button>
        </view>
      </view>
    </view>

    <ConfirmDialog
      :visible="confirmDialog.visible"
      :title="confirmDialog.title"
      :content="confirmDialog.content"
      :confirm-text="confirmDialog.confirmText"
      @cancel="confirmDialog.visible = false"
      @confirm="confirmAction"
    />
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue';

import ConfirmDialog from '@/components/ConfirmDialog.vue';
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { cancelOrder as cancelOrderApi, confirmOrderReceipt, pageOrderItems, pageOrders, type UserOrderDTO, type UserOrderItemDTO } from '@/api/user';
import { STATUS_CODES } from '@/generated/status-contracts';
import { navigateUser, showUserToast, statusText as mapStatusText, useUserState } from '@/stores/userState';
import { inventoryPaymentGate, shouldRefreshInventoryPayment } from '@/utils/inventory-payment-gate';
import { currentRouteQuery } from '@/utils/routeQuery';

type OrderView = UserOrderDTO & { stationName?: string; items?: UserOrderItemDTO[] };

const orderTrade = STATUS_CODES.ORDER_TRADE;
const orderFulfillment = STATUS_CODES.ORDER_FULFILLMENT;
const preparingFulfillmentStatuses: number[] = [
    orderFulfillment.WAIT_PURCHASE,
    orderFulfillment.WAIT_INBOUND,
    orderFulfillment.WAIT_PICK
];

const tabs = [
    { label: '全部', value: -1 },
    { label: '待付款', value: orderTrade.WAIT_PAY },
    { label: '备货中', value: orderFulfillment.WAIT_INBOUND },
    { label: '配送中', value: orderFulfillment.WAIT_DELIVERY },
    { label: '待提货', value: orderFulfillment.WAIT_PICKUP },
    { label: '已完成', value: orderFulfillment.PICKED },
    { label: '售后', value: 40 }
];

const state = useUserState();
const orders = ref<OrderView[]>([]);
const activeTab = ref(-1);
let inventoryRefreshTimer: ReturnType<typeof setInterval> | undefined;
const confirmDialog = reactive({
    visible: false,
    title: '',
    content: '',
    confirmText: '确认',
    action: '',
    orderId: 0,
    orderItemId: 0
});

const filteredOrders = computed(() => {
    if (activeTab.value === -1) {
        return orders.value;
    }
    if (activeTab.value === orderTrade.WAIT_PAY) {
        return orders.value.filter((item) => item.tradeStatus === orderTrade.WAIT_PAY);
    }
    if (activeTab.value === 40) {
        return orders.value.filter(hasAfterSale);
    }
    if (activeTab.value === orderFulfillment.WAIT_INBOUND) {
        return orders.value.filter((item) => preparingFulfillmentStatuses.includes(item.fulfillStatus)
            && item.tradeStatus !== orderTrade.WAIT_PAY && item.tradeStatus !== orderTrade.CANCELLED);
    }
    return orders.value.filter((item) => item.fulfillStatus === activeTab.value);
});
const preparingCount = computed(() => orders.value.filter((item) => preparingFulfillmentStatuses.includes(item.fulfillStatus)
    && item.tradeStatus !== orderTrade.WAIT_PAY && item.tradeStatus !== orderTrade.CANCELLED).length);
const afterSaleCount = computed(() => orders.value.filter(hasAfterSale).length);
const orderTotalAmount = computed(() => orders.value.reduce((sum, item) => sum + Number(item.payAmount || item.totalAmount || 0), 0).toFixed(2));

const statusTabMap: Record<string, number> = {
    all: -1,
    unpaid: orderTrade.WAIT_PAY,
    preparing: orderFulfillment.WAIT_INBOUND,
    picking: orderFulfillment.WAIT_INBOUND,
    paid: orderFulfillment.WAIT_INBOUND,
    shipping: orderFulfillment.WAIT_DELIVERY,
    delivery: orderFulfillment.WAIT_DELIVERY,
    pickup: orderFulfillment.WAIT_PICKUP,
    done: orderFulfillment.PICKED,
    completed: orderFulfillment.PICKED,
    aftersale: 40,
    refund: 40
};

function applyInitialStatusFilter() {
    const query = currentRouteQuery();
    const status = String(query.status || query.tab || '').toLowerCase();
    if (status && statusTabMap[status] !== undefined) {
        activeTab.value = statusTabMap[status];
    }
}

function syncStatusFromHash() {
    applyInitialStatusFilter();
}

async function loadData() {
    try {
        const page = await pageOrders(
            {
                pageNum: 1,
                pageSize: 20,
            },
            { silent: true }
        );
        const rows = (page?.list || []) as OrderView[];
        orders.value = rows;
        await loadOrderItems();
    } catch {
        orders.value = [];
        console.info('用户端订单接口不可用，订单页展示空状态');
    }
}

async function loadOrderItems() {
    if (!orders.value.length) {
        return;
    }
    try {
        const page = await pageOrderItems({ pageNum: 1, pageSize: 200 });
        const grouped = new Map<number, UserOrderItemDTO[]>();
        (page?.list || []).forEach((item) => {
            const list = grouped.get(Number(item.orderId)) || [];
            list.push(item);
            grouped.set(Number(item.orderId), list);
        });
        orders.value = orders.value.map((item) => ({
            ...item,
            items: grouped.get(Number(item.id)) || []
        }));
    } catch {
        orders.value = orders.value.map((item) => ({ ...item, items: [] }));
    }
}

async function refreshInventoryStatuses() {
    if (!orders.value.some(shouldRefreshInventoryPayment)) {
        return;
    }
    try {
        const page = await pageOrders(
            { pageNum: 1, pageSize: 20 },
            { silent: true }
        );
        const latestById = new Map((page?.list || []).map((item) => [Number(item.id), item]));
        orders.value = orders.value.map((item) => ({
            ...item,
            ...latestById.get(Number(item.id)),
            items: item.items
        }));
    } catch {
        // 保留当前订单快照，下次轮询继续查询，避免网络抖动误放行支付。
    }
}

function stationName(stationId: number) {
    return state.stations.find((item) => item.id === stationId)?.name || `自提点 ${stationId}`;
}

function fulfillText(status: number) {
    return mapStatusText('fulfill', status);
}

function pendingItem(order: OrderView) {
    return orderItems(order).find((item) => item.fulfillStatus === orderFulfillment.WAIT_PICKUP);
}

function afterSaleStatusOf(order: OrderView) {
    return orderItems(order).find((item) => Number(item.afterSaleStatus) > 0)?.afterSaleStatus;
}

function hasAfterSale(order: OrderView) {
    return afterSaleStatusOf(order) !== undefined;
}

function statusText(item: OrderView) {
    const gate = paymentGate(item);
    if (gate.state === 'failed') {
        return '库存不足，已关闭';
    }
    if (gate.state === 'confirming') {
        return '库存确认中';
    }
    if (item.tradeStatus === orderTrade.WAIT_PAY) {
        return mapStatusText('trade', orderTrade.WAIT_PAY);
    }
    if (item.tradeStatus === orderTrade.CANCELLED) {
        return mapStatusText('trade', orderTrade.CANCELLED);
    }
    const afterSaleStatus = afterSaleStatusOf(item);
    if (afterSaleStatus !== undefined) {
        return mapStatusText('afterSale', afterSaleStatus);
    }
    return fulfillText(item.fulfillStatus);
}

function statusClass(item: OrderView) {
    if (paymentGate(item).state === 'failed') {
        return 'rejected';
    }
    if (item.tradeStatus === orderTrade.WAIT_PAY) {
        return 'unpaid';
    }
    if (item.tradeStatus === orderTrade.CANCELLED) {
        return 'cancelled';
    }
    if (hasAfterSale(item)) {
        return 'rejected';
    }
    if (item.fulfillStatus === orderFulfillment.WAIT_PICKUP) {
        return 'pickup';
    }
    if (item.fulfillStatus === orderFulfillment.PICKED) {
        return 'done';
    }
    return 'preparing';
}

function canReviewOrder(item: OrderView) {
    return item.tradeStatus === orderTrade.COMPLETED && item.fulfillStatus === orderFulfillment.PICKED;
}

function orderQty(item: OrderView) {
    return orderItems(item).reduce((sum: number, product: UserOrderItemDTO) => sum + Number(product.qty || 0), 0);
}

function orderProductTitle(item: OrderView) {
    const products = orderItems(item);
    if (!products.length) {
        return '订单商品';
    }
    return products.length > 1 ? `${products[0].productName} 等 ${products.length} 件` : products[0].productName;
}

function orderProductSpec(item: OrderView) {
    const product = orderItems(item)[0];
    return product ? `${product.skuName} · 预计提货 ${product.expectedPickupDate || '待定'}` : '默认规格';
}

function orderItems(item: OrderView): UserOrderItemDTO[] {
    return item.items || [];
}

function orderItemImage(item: UserOrderItemDTO) {
    return item.mainImageUrl || '/static/user-home/shop-detail.jpg';
}

function backgroundImageStyle(url?: string) {
    return {
        backgroundImage: `url("${url || '/static/user-home/shop-detail.jpg'}")`
    };
}

function copyOrderNo(orderNo: string) {
    uni.setClipboardData({
        data: orderNo,
        success() {
            showUserToast('订单号已复制');
        }
    });
}

function paymentGate(item: OrderView) {
    return inventoryPaymentGate(item);
}

function openPay(item: OrderView) {
    const gate = paymentGate(item);
    if (!gate.canPay) {
        showUserToast(gate.message, 'warn');
        return;
    }
    navigateUser(`/pages/payment/index?orderId=${item.id}`);
}

function openDetail(id: number) {
    navigateUser(`/pages/order/detail?id=${id}`);
}

function openReview(id: number) {
    navigateUser(`/pages/order/review?id=${id}`);
}

function cancelOrder(id: number) {
    confirmDialog.visible = true;
    confirmDialog.title = '取消订单';
    confirmDialog.content = `确认取消订单 ${id}？未支付订单取消后会释放库存。`;
    confirmDialog.confirmText = '确认取消';
    confirmDialog.action = 'cancel';
    confirmDialog.orderId = id;
}

function confirmReceive(id: number, itemId: number) {
    confirmDialog.visible = true;
    confirmDialog.title = '确认收货';
    confirmDialog.content = `确认订单 ${id} 的该商品已提货？全部商品行确认后订单才会完成。`;
    confirmDialog.confirmText = '确认收货';
    confirmDialog.action = 'receive';
    confirmDialog.orderId = id;
    confirmDialog.orderItemId = itemId;
}

async function confirmAction() {
    confirmDialog.visible = false;
    try {
        if (confirmDialog.action === 'receive') {
            await confirmOrderReceipt(confirmDialog.orderId, confirmDialog.orderItemId, {});
            showUserToast('已确认收货');
        } else {
            await cancelOrderApi(confirmDialog.orderId, { cancelReason: '用户取消订单' });
            showUserToast('订单已取消');
        }
        await loadData();
    } catch {
        showUserToast(confirmDialog.action === 'receive' ? '确认收货失败' : '取消订单失败', 'warn');
    }
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

function goHome() {
    navigateUser('/pages/home/index', true);
}

onMounted(() => {
    applyInitialStatusFilter();
    if (typeof window !== 'undefined') {
        window.addEventListener('hashchange', syncStatusFromHash);
    }
    void loadData();
    inventoryRefreshTimer = setInterval(() => void refreshInventoryStatuses(), 1500);
});

onUnmounted(() => {
    if (typeof window !== 'undefined') {
        window.removeEventListener('hashchange', syncStatusFromHash);
    }
    if (inventoryRefreshTimer) {
        clearInterval(inventoryRefreshTimer);
    }
});
</script>

<style lang="scss" scoped>
.order-page {
  min-height: 100vh;
  padding: 0 0 176rpx;
  background: #f7eee5;
}

.order-list-head {
  min-height: 356rpx;
  padding: 88rpx 28rpx 0;
  color: #ffffff;
  background:
    linear-gradient(135deg, #cf4b34 0%, #e78359 58%, #f2bc98 100%) top / 100% 300rpx no-repeat,
    #f7eee5;
  overflow: visible;
}

.order-nav,
.order-card-top,
.order-station,
.order-product-row,
.order-product-preview,
.order-meta-line,
.order-card-actions,
.order-action-buttons {
  display: flex;
  align-items: center;
}

.order-nav {
  display: grid;
  grid-template-columns: 84rpx minmax(0, 1fr) 84rpx;
  gap: 16rpx;
  align-items: center;
  min-height: 60rpx;
}

.order-back {
  width: 60rpx;
  min-width: 60rpx;
  height: 60rpx;
  min-height: 60rpx;
  padding: 0;
  color: $c-text !important;
  background: rgba(255, 255, 255, 0.94) !important;
  border: 0;
  border-radius: 999rpx !important;
  box-shadow: none;
  font-size: 46rpx;
  font-weight: 900;
  line-height: 68rpx;
}

.order-nav .uni-inline-bold {
  justify-self: center;
  color: #ffffff;
  font-size: 34rpx;
  font-weight: 900;
  line-height: 1.2;
  text-shadow: 0 2rpx 4rpx rgba(126, 43, 25, 0.16);
}

.order-nav .uni-inline-text {
  justify-self: end;
  color: rgba(255, 255, 255, 0.9);
  font-size: 26rpx;
  line-height: 1;
}

.order-summary-card {
  margin: 28rpx 0 0;
  padding: 24rpx;
  color: $c-text;
  border: 1rpx solid rgba(255, 255, 255, 0.76);
  background: rgba(255, 255, 255, 0.96);
  border-radius: 44rpx;
  box-shadow: 0 24rpx 48rpx rgba(117, 69, 40, 0.14);
}

.order-summary-card .uni-strong-text {
  display: block;
  margin: 0 0 18rpx;
  color: $c-text;
  font-size: 36rpx;
  font-weight: 900;
  line-height: 1.12;
}

.order-count-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14rpx;
}

.order-count-grid button,
.order-count-grid :deep(uni-button) {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  min-width: 0;
  min-height: 92rpx;
  padding: 12rpx 10rpx;
  color: #6f584e !important;
  background: #fff9f5 !important;
  border: 1rpx solid #efd7c8;
  border-radius: 22rpx !important;
  box-shadow: none;
  font-size: 26rpx;
  font-weight: 700;
  line-height: 1.15;
  text-align: center;
}

.order-count-grid .uni-inline-bold {
  display: block;
  overflow: hidden;
  max-width: 100%;
  color: #d84e34;
  font-size: 30rpx;
  font-weight: 900;
  line-height: 1.1;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-panel {
  padding: 20rpx 24rpx 0;
  background: #f7eee5;
}

.order-search-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
  height: 72rpx;
  margin: 0 0 18rpx;
  padding: 0 26rpx;
  color: $c-text;
  background: #ffffff;
  border: 0;
  border-radius: 999rpx;
  box-shadow: 0 16rpx 40rpx rgba(110, 68, 42, 0.08);
  font-size: 26rpx;
  font-weight: 900;
  line-height: 1;
}

.order-search-row .uni-inline-bold {
  overflow: hidden;
  min-width: 0;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-search-row .uni-inline-text {
  color: #d84e34;
  font-size: 30rpx;
}

.order-tabs {
  display: flex;
  flex-wrap: nowrap;
  gap: 16rpx;
  width: 100%;
  margin: 0 0 16rpx;
  padding: 0 0 4rpx;
  white-space: nowrap;
  box-sizing: border-box;
}

.order-tabs button,
.order-tabs :deep(uni-button) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: 0 0 auto;
  min-width: 104rpx;
  height: 58rpx;
  min-height: 58rpx;
  margin-right: 16rpx;
  padding: 0 24rpx;
  color: #6d554b !important;
  background: rgba(255, 255, 255, 0.88) !important;
  border: 1rpx solid #ead7cb;
  border-radius: 999rpx !important;
  font-size: 26rpx;
  font-weight: 800;
  line-height: 1;
  box-shadow: none;
}

.order-tabs button.active,
.order-tabs :deep(uni-button.active) {
  color: #ffffff !important;
  background: $c-text !important;
  border-color: $c-text;
  box-shadow: 0 16rpx 36rpx rgba(23, 32, 51, 0.18);
}

.order-list {
  display: grid;
  gap: 16rpx;
  padding: 0;
}

.order-card,
.order-empty {
  padding: 22rpx;
  background: #ffffff;
  border: 1rpx solid #efd8ca;
  border-radius: 28rpx;
  box-shadow: 0 8rpx 24rpx rgba(105, 66, 41, 0.05);
  overflow: hidden;
}

.order-card-top {
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
  margin-bottom: 16rpx;
  flex-wrap: nowrap;
}

.order-station {
  align-items: flex-start;
  flex-direction: column;
  gap: 8rpx;
  min-width: 0;
}

.order-station .uni-inline-bold {
  overflow: hidden;
  max-width: 410rpx;
  color: $c-text;
  font-size: 28rpx;
  font-weight: 900;
  line-height: 1.2;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-no-copy,
.order-station :deep(uni-button) {
  justify-content: flex-start;
  min-height: 34rpx;
  padding: 0;
  color: $c-muted !important;
  background: transparent !important;
  border-radius: 0 !important;
  box-shadow: none;
  font-size: 26rpx;
  line-height: 1.25;
}

.order-status {
  min-height: 46rpx;
  padding: 0 16rpx;
  color: #9d5b00;
  background: #fff4d8;
  border: 1rpx solid #f1d28f;
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
  line-height: 46rpx;
  white-space: nowrap;
  box-shadow: none;
}

.order-status.preparing {
  color: #14724a;
  background: #effaf4;
  border-color: #ccebdc;
}

.order-status.pickup {
  color: #3452a4;
  background: #eef3ff;
  border-color: #d1dcff;
}

.order-status.done {
  color: $c-text;
  background: #f2f5fa;
  border-color: #dbe2ee;
}

.order-status.rejected {
  color: #b73518;
  background: #fff1ee;
  border-color: #f3c7bd;
}

.order-status.cancelled {
  color: #6d7280;
  background: #f3f4f6;
  border-color: #d9dce3;
}

.order-product-row {
  min-height: 112rpx;
  gap: 16rpx;
  margin: 16rpx 0;
  padding: 16rpx 0;
  background: transparent;
  border-top: 1rpx solid #f0ddd2;
  border-bottom: 1rpx solid #f0ddd2;
  border-radius: 0;
}

.order-product-preview {
  flex-direction: row-reverse;
  min-width: 116rpx;
}

.order-thumb {
  display: grid;
  width: 96rpx;
  height: 96rpx;
  margin-left: -54rpx;
  color: #7c1d12;
  background: linear-gradient(135deg, #fff4c7, #f05a37);
  border: 4rpx solid #ffffff;
  border-radius: 24rpx;
  font-weight: 900;
  place-items: center;
  box-shadow: 0 10rpx 24rpx rgba(23, 32, 51, 0.1);
  overflow: hidden;
}

.order-thumb-img {
  display: block;
  width: 100%;
  height: 100%;
  border-radius: 20rpx;
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.order-product-main {
  min-width: 0;
  flex: 1;
}

.order-product-main .uni-heading-4,
.order-product-main .uni-paragraph {
  overflow: hidden;
  margin: 0;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-product-main .uni-heading-4 {
  color: $c-text;
  font-size: 26rpx;
  font-weight: 900;
  line-height: 1.2;
}

.order-product-main .uni-paragraph {
  margin-top: 6rpx;
  color: $c-muted;
  font-size: 25rpx;
  line-height: 1.35;
}

.order-arrow {
  color: #b07655;
  font-size: 36rpx;
  font-weight: 900;
}

.order-meta-line {
  justify-content: space-between;
  flex-wrap: nowrap;
  gap: 16rpx;
  margin-top: 0;
  color: #7b6258;
  font-size: 26rpx;
  line-height: 1.25;
}

.order-total {
  color: $c-text;
  font-size: 26rpx;
  font-weight: 800;
  text-align: right;
  white-space: nowrap;
}

.order-total .uni-inline-bold {
  color: #d84e34;
  font-size: 30rpx;
  font-weight: 900;
}

.order-card-actions {
  align-items: flex-end;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16rpx;
  margin-top: 20rpx;
}

.pay-countdown {
  display: inline-flex;
  align-items: center;
  min-height: 48rpx;
  padding: 0 16rpx;
  color: #b06c00;
  background: #fff4d8;
  border-radius: 999rpx;
  font-size: 25rpx;
  font-weight: 900;
  white-space: nowrap;
}

.order-action-buttons {
  justify-content: flex-end;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-left: auto;
}

.order-action-buttons button,
.order-action-buttons :deep(uni-button) {
  min-width: 0;
  height: 56rpx;
  min-height: 56rpx;
  padding: 0 28rpx;
  color: $c-primary-ink !important;
  background: #ffffff !important;
  border: 1rpx solid #f1c9bb;
  border-radius: 999rpx !important;
  font-size: 26rpx;
  font-weight: 900;
  line-height: 1;
  box-shadow: none;
}

.order-action-buttons button.primary,
.order-action-buttons :deep(uni-button.primary) {
  color: #ffffff !important;
  background: #d84e34 !important;
  border-color: #d84e34;
  box-shadow: 0 10rpx 24rpx rgba(216, 78, 52, 0.18);
}

.order-action-buttons button.primary[disabled],
.order-action-buttons :deep(uni-button.primary[disabled]) {
  color: #8b817b !important;
  background: #eee3dc !important;
  border-color: #dfd1c8;
  box-shadow: none;
}

.order-empty {
  display: grid;
  justify-items: center;
  gap: 12rpx;
  padding: 42rpx 24rpx;
  text-align: center;
}

.order-empty .uni-inline-bold {
  color: $c-text;
  font-size: 32rpx;
}

.order-empty .uni-inline-text {
  color: $c-muted;
  font-size: 26rpx;
  line-height: 1.45;
}

.order-empty button {
  min-height: 64rpx;
  margin-top: 8rpx;
  padding: 0 26rpx;
  font-size: 26rpx;
}
</style>
