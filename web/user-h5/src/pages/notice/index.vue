<template>
  <view class="service-page shop-page" data-m-page="productNotices">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">商品通知</b>
        <span class="uni-inline-text">{{ noticeProducts.length }}个</span>
      </view>
    </view>

    <view class="service-list">
      <view
        v-for="item in noticeProducts"
        :key="item.noticeId || item.productId"
        class="service-product-row"
        @click="openDetail(item.productId)"
      >
        <view class="service-product-thumb" :style="serviceProductThumbStyle(item.mainImageUrl)" />
        <view class="service-product-main">
          <b class="uni-inline-bold">{{ item.productName }}</b>
          <span class="uni-inline-text">到货提醒已开启<br />{{ state.station.name }} 有货后通知你</span>
          <em class="uni-inline-emphasis">{{ productSpecText(item) }} · {{ formatTime(item.noticeTime) }}</em>
        </view>
        <button class="uni-inline-bold service-action danger" @click.stop="cancelNotice(item)">删除</button>
      </view>

      <EmptyActionCard
        v-if="!loading && noticeProducts.length === 0"
        title="暂无商品通知"
        sub="订阅到货提醒后会显示在这里。"
        icon="铃"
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
import { deleteProductNotice, pageProductNotices, type UserProductCardDTO } from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';
import { productSpecText, shopImageAssets, withProductImages } from '@/utils/userFallbackData';

const state = useUserState();
const noticeProducts = ref<UserProductCardDTO[]>([]);
const loading = ref(false);

async function loadData() {
    loading.value = true;
    try {
        const page = await pageProductNotices(
            { pageNum: 1, pageSize: 50, cityId: state.city.id, stationId: state.station.id },
            { silent: true }
        );
        noticeProducts.value = withProductImages(page?.list || []);
    } catch (error) {
        noticeProducts.value = [];
        console.info('商品通知接口加载失败，已展示空通知', error);
    } finally {
        loading.value = false;
    }
}

async function cancelNotice(item: UserProductCardDTO) {
    if (!item.noticeId) {
        return;
    }
    try {
        await deleteProductNotice(item.noticeId, {});
        state.notices.delete(item.productId);
        noticeProducts.value = noticeProducts.value.filter((row) => row.noticeId !== item.noticeId);
        showUserToast('已取消到货提醒');
    } catch (error) {
        console.info('取消商品通知失败', error);
        showUserToast('取消失败，请稍后重试', 'warn');
    }
}

function serviceProductThumbStyle(url?: string) {
    return {
        backgroundImage: `url("${url || shopImageAssets.detail}")`
    };
}

function formatTime(value?: string) {
    return value ? value.replace('T', ' ').slice(0, 16) : '--';
}

function openDetail(productId: number) {
    navigateUser(`/pages/product/detail?id=${productId}`);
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
