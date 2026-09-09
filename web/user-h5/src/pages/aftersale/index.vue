<template>
  <view class="service-page shop-page" data-m-page="afterSale">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">售后记录</b>
        <span class="uni-inline-text">{{ afterSales.length }}单</span>
      </view>
    </view>

    <view class="service-list">
      <view class="service-filter-strip">
        <text
          v-for="item in statusTabs"
          :key="item.label"
          class="pill"
          :class="{ active: status === item.value }"
          @click="selectStatus(item.value)"
        >
          {{ item.label }}
        </text>
      </view>

      <view
        v-for="item in afterSales"
        :key="item.id"
        class="after-sale-record service-card"
        @click="openDetail(item.id)"
      >
        <view class="after-sale-top">
          <view>
            <b class="uni-inline-bold">{{ item.afterSaleNo }}</b>
            <span class="uni-inline-text">订单 {{ item.orderNo }} · 退款 ¥{{ item.refundAmount }}</span>
          </view>
          <text class="pill">{{ statusLabel(item.status) }}</text>
        </view>
        <view class="after-sale-meta">
          <span class="uni-inline-text">{{ item.applyReason || '售后原因待同步' }}</span>
          <span class="uni-inline-text">{{ item.createTime || '创建时间待同步' }}</span>
        </view>
        <view class="receiver-actions">
          <button class="uni-inline-bold service-action" @click.stop="openDetail(item.id)">详情</button>
          <button v-if="item.status === 10" class="uni-inline-bold service-action danger" @click.stop="askCancel(item.id)">撤销申请</button>
        </view>
      </view>

      <EmptyActionCard
        v-if="afterSales.length === 0"
        title="暂无售后记录"
        sub="可在已完成订单中申请售后。"
        icon="售"
        button-text="看订单"
        @action="goOrder"
      />
    </view>

    <ConfirmDialog
      :visible="cancelDialog.visible"
      title="确认撤销售后"
      content="撤销后售后单保留为已撤销，仍在售后期内可重新申请。"
      confirm-text="撤销"
      danger
      @cancel="cancelDialog.visible = false"
      @confirm="confirmCancel"
    />
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';

import ConfirmDialog from '@/components/ConfirmDialog.vue';
import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { cancelAfterSale, pageAfterSales, type UserAfterSaleDTO } from '@/api/user';
import { navigateUser, showUserToast, statusText, useUserState } from '@/stores/userState';

const state = useUserState();
const status = ref<number | undefined>();
const afterSales = ref<UserAfterSaleDTO[]>([]);
const statusTabs = [
    { label: '全部', value: undefined },
    { label: '待审核', value: 10 },
    { label: '退货中', value: 20 },
    { label: '退款中', value: 30 },
    { label: '已完成', value: 40 },
    { label: '驳回', value: 60 }
];
const cancelDialog = reactive({
    visible: false,
    id: 0
});

async function loadAfterSales() {
    try {
        const page = await pageAfterSales(
            {
                pageNum: 1,
                pageSize: 20,
                status: status.value
            },
            { silent: true }
        );
        afterSales.value = page?.list || [];
    } catch {
        afterSales.value = [];
        console.info('用户端售后接口不可用，售后页展示空状态');
    }
}

function selectStatus(value?: number) {
    status.value = value;
    void loadAfterSales();
}

function openDetail(id: number) {
    navigateUser(`/pages/aftersale/detail?id=${id}`);
}

function statusLabel(value: number) {
    return statusText('afterSale', value);
}

function askCancel(id: number) {
    cancelDialog.id = id;
    cancelDialog.visible = true;
}

async function confirmCancel() {
    cancelDialog.visible = false;
    try {
        await cancelAfterSale(cancelDialog.id, {});
        showUserToast('售后已撤销');
        await loadAfterSales();
    } catch {
        showUserToast('撤销售后失败，请稍后重试', 'warn');
    }
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

function goOrder() {
    navigateUser('/pages/order/index', true);
}

onMounted(() => {
    void loadAfterSales();
});
</script>

<style lang="scss" scoped>
.after-sale-record {
  display: grid;
  gap: 16rpx;
  padding: 22rpx;
}

.after-sale-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}

.after-sale-top view {
  min-width: 0;
}

.after-sale-top .uni-inline-bold,
.after-sale-top .uni-inline-text,
.after-sale-meta .uni-inline-text {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.after-sale-top .uni-inline-bold {
  color: #172033;
  font-size: 28rpx;
  font-weight: 900;
}

.after-sale-top .uni-inline-text,
.after-sale-meta .uni-inline-text {
  margin-top: 6rpx;
  color: #8c6a58;
  font-size: 25rpx;
}

.after-sale-meta {
  display: grid;
  gap: 6rpx;
  padding: 16rpx;
  background: #fffaf6;
  border-radius: 18rpx;
}
</style>
