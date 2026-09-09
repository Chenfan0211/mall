<template>
  <view class="service-page shop-page" data-m-page="favorites">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">我的收藏</b>
        <span class="uni-inline-text">{{ products.length }}个</span>
      </view>
    </view>

    <view class="service-list">
      <view class="pay-result-actions">
        <button @click="reload">刷新收藏</button>
        <button @click="goHome">去首页逛逛</button>
      </view>

      <view
        v-for="item in products"
        :key="item.productId"
        class="service-product-row"
        :class="{ invalid: isSoldout(item) }"
        @click="openDetail(item.productId)"
      >
        <view class="service-product-thumb" :style="serviceProductThumbStyle(item.mainImageUrl)" />
        <view class="service-product-main">
          <b class="uni-inline-bold">{{ item.productName }}</b>
          <span class="uni-inline-text">{{ productSpecText(item) }}<br />¥{{ displayPrice(item) }}{{ isSoldout(item) ? ' · 已售罄' : '' }}</span>
          <em class="uni-inline-emphasis">{{ isSoldout(item) ? '商品已售罄或下架' : `收藏时间 ${formatTime(item.favoriteTime)}` }}</em>
        </view>
        <button class="uni-inline-bold service-action" :class="{ used: isSoldout(item) }" @click.stop="isSoldout(item) ? removeFavorite(item.productId) : openDetail(item.productId)">
          {{ isSoldout(item) ? '移除' : '去看看' }}
        </button>
      </view>

      <EmptyActionCard
        v-if="!loading && products.length === 0"
        title="暂无收藏商品"
        sub="收藏商品后会显示在这里。"
        icon="藏"
        button-text="去首页逛逛"
        @action="goHome"
      />
    </view>

    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';

import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { deleteFavorite, pageFavorites, type UserProductCardDTO } from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';
import { fallbackProductImages, isSoldout, productSpecText, withProductImages } from '@/utils/userFallbackData';

const state = useUserState();
const products = ref<UserProductCardDTO[]>([]);
const loading = ref(false);

async function loadData() {
    loading.value = true;
    try {
        const page = await pageFavorites(
            { pageNum: 1, pageSize: 50, cityId: state.city.id, stationId: state.station.id },
            { silent: true }
        );
        products.value = withProductImages(page?.list || []);
    } catch (error) {
        products.value = [];
        console.info('收藏接口加载失败，已展示空收藏', error);
    } finally {
        loading.value = false;
    }
}

function reload() {
    void loadData();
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

async function removeFavorite(productId: number) {
    try {
        await deleteFavorite(productId, { stationId: state.station.id });
        products.value = products.value.filter((item) => item.productId !== productId);
        state.favorites.delete(productId);
        showUserToast('已移除收藏');
    } catch (error) {
        console.info('取消收藏失败', error);
        showUserToast('取消收藏失败，请稍后重试', 'warn');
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
