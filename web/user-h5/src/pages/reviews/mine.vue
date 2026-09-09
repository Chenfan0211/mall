<template>
  <view class="service-page shop-page my-reviews-page" data-m-page="myReviews">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">我的评论</b>
        <span class="uni-inline-text">{{ reviews.length }}条</span>
      </view>
    </view>

    <view class="service-list">
      <view class="service-filter-strip">
        <text v-for="item in filters" :key="item.label" class="pill" :class="{ active: activeFilter === item.value }" @click="activeFilter = item.value">
          {{ item.label }}
        </text>
      </view>

      <view v-for="item in filteredReviews" :key="item.id" class="service-product-row review-service-row" @click="openProduct(item.productId)">
        <view class="service-product-thumb review-score-thumb" :style="reviewThumbStyle()">
          <span class="uni-inline-text">{{ item.score }}分</span>
        </view>
        <view class="service-product-main">
          <b class="uni-inline-bold">{{ item.commentNo || `评论 ${item.id}` }}</b>
          <span class="uni-inline-text">商品ID {{ item.productId }}<br />{{ formatTime(item.createTime) }}</span>
          <p class="uni-paragraph">{{ item.content }}</p>
          <em class="uni-inline-emphasis">{{ Number(item.score) >= 4 ? '好评' : '待跟进' }}</em>
        </view>
        <button class="uni-inline-bold service-action" @click.stop="openProduct(item.productId)">查看商品</button>
      </view>

      <EmptyActionCard
        v-if="!loading && filteredReviews.length === 0"
        title="暂无评论信息"
        sub="完成订单评价后会从后端评论接口展示在这里。"
        icon="评"
        button-text="去首页逛逛"
        @action="goHome"
      />
    </view>
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';

import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { pageComments, type UserCommentDTO } from '@/api/user';
import { navigateUser, useUserState } from '@/stores/userState';
import { fallbackProductImages } from '@/utils/userFallbackData';

const state = useUserState();
const activeFilter = ref('all');
const reviews = ref<UserCommentDTO[]>([]);
const loading = ref(false);
const filters = [
    { label: '全部', value: 'all' },
    { label: '好评', value: 'good' },
    { label: '待跟进', value: 'low' }
];
const filteredReviews = computed(() => {
    if (activeFilter.value === 'good') {
        return reviews.value.filter((item) => Number(item.score) >= 4);
    }
    if (activeFilter.value === 'low') {
        return reviews.value.filter((item) => Number(item.score) < 4);
    }
    return reviews.value;
});

async function loadReviews() {
    loading.value = true;
    try {
        const page = await pageComments({ pageNum: 1, pageSize: 50, sortField: 'latest', sortOrder: 'desc' }, { silent: true });
        reviews.value = page?.list || [];
    } catch (error) {
        reviews.value = [];
        console.info('我的评论接口加载失败，页面展示空态', error);
    } finally {
        loading.value = false;
    }
}

function openProduct(productId: number) {
    navigateUser(`/pages/product/detail?id=${productId}`);
}

function reviewThumbStyle() {
    return {
        backgroundImage: `url("${fallbackProductImages[0]}")`
    };
}

function formatTime(value?: string) {
    return value ? value.replace('T', ' ').slice(0, 16) : '--';
}

function goHome() {
    navigateUser('/pages/home/index', true);
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

onMounted(() => {
    void loadReviews();
});
</script>

<style lang="scss" scoped>
.review-service-row {
  align-items: start;
}

.review-score-thumb {
  position: relative;
  color: #c2412d;
  font-size: 28rpx;
}

.review-score-thumb .uni-inline-text {
  position: absolute;
  right: 8rpx;
  bottom: 8rpx;
  padding: 4rpx 10rpx;
  color: #ffffff;
  background: rgba(23, 32, 51, 0.64);
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
}
</style>
