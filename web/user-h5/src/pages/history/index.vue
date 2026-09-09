<template>
  <view class="service-page shop-page" data-m-page="browseHistory">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">浏览历史</b>
        <span class="uni-inline-text">{{ products.length }}条</span>
      </view>
    </view>

    <view class="service-list">
      <view class="pay-result-actions">
        <button @click="clearVisible = true">清空浏览历史</button>
        <button @click="goHome">去首页逛逛</button>
      </view>

      <view v-if="products.length > 0" class="history-date-group">
        <view class="history-date-title">最近浏览<span class="uni-inline-text">{{ products.length }}条</span></view>
        <view
          v-for="item in products"
          :key="`${item.productId}-${item.browseTime}`"
          class="service-product-row"
          @click="openDetail(item.productId)"
        >
          <view class="service-product-thumb" :style="serviceProductThumbStyle(item.mainImageUrl)" />
          <view class="service-product-main">
            <b class="uni-inline-bold">{{ item.productName }}</b>
            <span class="uni-inline-text">{{ productSpecText(item) }}<br />¥{{ displayPrice(item) }} · 库存 {{ item.availableQty }}</span>
            <em class="uni-inline-emphasis">最近浏览 {{ formatTime(item.browseTime) }}</em>
          </view>
          <button class="uni-inline-bold service-action" @click.stop="openDetail(item.productId)">再次查看</button>
        </view>
      </view>

      <EmptyActionCard
        v-if="!loading && products.length === 0"
        title="暂无浏览历史"
        sub="最近浏览的商品会显示在这里。"
        icon="史"
        button-text="去首页逛逛"
        @action="goHome"
      />
    </view>

    <ConfirmDialog
      :visible="clearVisible"
      title="清空浏览历史"
      content="清空后将不再展示浏览记录。"
      confirm-text="确认清空"
      danger
      @cancel="clearVisible = false"
      @confirm="confirmClear"
    />
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';

import ConfirmDialog from '@/components/ConfirmDialog.vue';
import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { clearBrowseHistory, pageBrowseHistory, type UserProductCardDTO } from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';
import { fallbackProductImages, productSpecText, withProductImages } from '@/utils/userFallbackData';

const state = useUserState();
const products = ref<UserProductCardDTO[]>([]);
const loading = ref(false);
const clearVisible = ref(false);

async function loadData() {
    loading.value = true;
    try {
        const page = await pageBrowseHistory(
            { pageNum: 1, pageSize: 50, cityId: state.city.id, stationId: state.station.id },
            { silent: true }
        );
        products.value = withProductImages(page?.list || []);
    } catch (error) {
        products.value = [];
        console.info('浏览历史接口加载失败，已展示空历史', error);
    } finally {
        loading.value = false;
    }
}

function openDetail(productId: number) {
    navigateUser(`/pages/product/detail?id=${productId}`);
}

function serviceProductThumbStyle(url?: string) {
    return {
        backgroundImage: `url("${url || fallbackProductImages[0]}")`
    };
}

function displayPrice(item: UserProductCardDTO) {
    return item.minSalePrice || item.salePrice;
}

async function confirmClear() {
    try {
        await clearBrowseHistory({ stationId: state.station.id });
        products.value = [];
        showUserToast('浏览历史已清空');
    } catch (error) {
        console.info('清空浏览历史失败', error);
        showUserToast('清空失败，请稍后重试', 'warn');
    } finally {
        clearVisible.value = false;
    }
}

function formatTime(value?: string) {
    return value ? value.replace('T', ' ').slice(0, 16) : '--';
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

function goHome() {
    navigateUser('/pages/home/index', true);
}

onMounted(() => {
    void loadData();
});
</script>

<style lang="scss" scoped>
.history-date-group {
  display: grid;
  gap: 14rpx;
}

.history-date-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #172033;
  font-size: 26rpx;
  font-weight: 900;
}

.history-date-title .uni-inline-text {
  color: #8c6a58;
  font-size: 25rpx;
}
</style>
