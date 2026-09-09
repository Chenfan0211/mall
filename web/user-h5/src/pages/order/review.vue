<template>
  <view class="order-detail-page shop-page order-review-page" data-m-page="orderReview">
    <view class="order-detail-hero">
      <view class="order-hero-img" :style="backgroundImageStyle(heroImage)" />
      <view class="order-hero-mask"></view>
      <view class="order-detail-nav">
        <button class="uni-inline-bold order-detail-back" @click="goBack">‹</button>
        <b class="uni-inline-bold">订单评价</b>
        <span class="uni-inline-text">提交评价</span>
      </view>
      <view class="order-detail-status">
        <span class="uni-inline-text order-status">评价</span>
        <h2 class="uni-heading-2">评价商品</h2>
        <p class="uni-paragraph">选择商品后填写评价。</p>
      </view>
    </view>

    <view class="order-detail-body">
      <view v-if="orderItems.length" class="order-info-card">
        <h3 class="uni-heading-3">选择评价商品</h3>
        <view
          v-for="item in orderItems"
          :key="item.id"
          class="review-pick-row"
          :class="{ active: activeItemId === item.id }"
          @click="activeItemId = item.id"
        >
          <view class="review-pick-thumb" :style="backgroundImageStyle(item.mainImageUrl)" />
          <view>
            <b class="uni-inline-bold">{{ item.productName }}</b>
            <span class="uni-inline-text">{{ item.skuName }} · x{{ item.qty }}</span>
          </view>
        </view>
      </view>

      <EmptyActionCard
        v-else
        title="未找到订单商品"
        sub="请从订单详情进入评价，或稍后刷新订单数据。"
        icon="单"
        button-text="看订单"
        @action="goOrder"
      />

      <view class="order-info-card">
        <h3 class="uni-heading-3">商品评分</h3>
        <view class="star-row">
          <text v-for="item in 5" :key="item" :class="{ active: score >= item }" @click="score = item">★</text>
        </view>
        <view class="chip-row">
          <text v-for="item in tags" :key="item" class="pill" :class="{ active: selectedTags.includes(item) }" @click="toggleTag(item)">
            {{ item }}
          </text>
        </view>
      </view>

      <view class="order-info-card service-form-card">
        <h3 class="uni-heading-3">评价内容</h3>
        <textarea v-model="content" maxlength="200" placeholder="说说商品新鲜度、包装和提货体验" />
        <view class="review-image-row">
          <view
            v-for="(item, index) in uploadedImages"
            :key="item.fileUrl"
            class="review-upload-thumb"
            :style="backgroundImageStyle(item.fileUrl)"
          >
            <button type="button" @click.stop="removeImage(index)">×</button>
          </view>
          <button v-if="uploadedImages.length < 6" class="uni-inline-bold plain small upload-image-btn" :disabled="uploading" @click="addImage">
            {{ uploading ? '上传中...' : '上传图片' }}
          </button>
        </view>
      </view>

      <view class="detail-action-row">
        <button class="uni-inline-bold plain" @click="goBack">返回</button>
        <button class="uni-inline-bold primary" :disabled="!canSubmit" @click="submitReview">提交评价</button>
      </view>
    </view>

    <UserToast />
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';

import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserToast from '@/components/UserToast.vue';
import { pageOrderItems, submitComment, uploadUserImage, type UserFileAssetDTO, type UserOrderItemDTO } from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';

const state = useUserState();
const orderItems = ref<UserOrderItemDTO[]>([]);
const activeItemId = ref<number>();
const score = ref(5);
const content = ref('');
const selectedTags = ref<string[]>([]);
const uploadedImages = ref<UserFileAssetDTO[]>([]);
const uploading = ref(false);
const fallbackOrderImage = '/static/user-home/shop-detail.jpg';
const tags = ['新鲜', '包装好', '提货方便', '分量足', '有破损', '不新鲜'];
const canSubmit = computed(() => Boolean(activeItemId.value && content.value.trim().length >= 4));
const activeItem = computed(() => orderItems.value.find((item) => item.id === activeItemId.value) || orderItems.value[0]);
const heroImage = computed(() => activeItem.value?.mainImageUrl || fallbackOrderImage);

async function loadOrder() {
    const pages = getCurrentPages();
    const current = pages[pages.length - 1] as { options?: Record<string, string> };
    const id = Number(current.options?.id || current.options?.orderId || 0);
    if (!id) {
        orderItems.value = [];
        return;
    }
    try {
        const page = await pageOrderItems({ pageNum: 1, pageSize: 200 });
        orderItems.value = (page?.list || []).filter((item) => Number(item.orderId) === id);
        activeItemId.value = orderItems.value[0]?.id;
    } catch (error) {
        orderItems.value = [];
        console.info('订单评价商品接口加载失败，页面展示空态', error);
    }
}

function toggleTag(tag: string) {
    selectedTags.value = selectedTags.value.includes(tag)
        ? selectedTags.value.filter((item) => item !== tag)
        : [...selectedTags.value, tag];
}

function backgroundImageStyle(url?: string) {
    return {
        backgroundImage: `url("${url || fallbackOrderImage}")`
    };
}

async function addImage() {
    if (uploadedImages.value.length >= 6 || uploading.value) {
        return;
    }
    try {
        const chooseResult = await chooseImage(6 - uploadedImages.value.length);
        uploading.value = true;
        for (const filePath of chooseResult) {
            const file = await uploadUserImage({
                filePath,
                bizType: 'USER_REVIEW_IMAGE',
                bizNo: activeItem.value?.id
            });
            uploadedImages.value = [...uploadedImages.value, file];
        }
        showUserToast('图片上传成功', 'success');
    } catch (error) {
        console.info('评价图片上传失败', error);
        showUserToast(error instanceof Error ? error.message : '图片上传失败', 'warn');
    } finally {
        uploading.value = false;
    }
}

function chooseImage(count: number) {
    return new Promise<string[]>((resolve, reject) => {
        uni.chooseImage({
            count,
            sizeType: ['compressed'],
            sourceType: ['album', 'camera'],
            success(result) {
                resolve((result.tempFilePaths || []).map(String));
            },
            fail(error) {
                reject(error);
            }
        });
    });
}

function removeImage(index: number) {
    uploadedImages.value = uploadedImages.value.filter((_, currentIndex) => currentIndex !== index);
}

async function submitReview() {
    if (!canSubmit.value) {
        showUserToast('请填写至少 4 个字的评价内容', 'warn');
        return;
    }
    if (!activeItem.value) {
        showUserToast('请选择评价商品', 'warn');
        return;
    }
    try {
        await submitComment({
            orderItemId: activeItem.value.id,
            score: score.value,
            content: content.value.trim(),
            imageJson: JSON.stringify(uploadedImages.value.map((item) => item.fileUrl))
        });
        showUserToast('评价已提交', 'success');
        goOrder();
    } catch (error) {
        console.info('评价提交失败', error);
        showUserToast('评价提交失败，请稍后重试', 'warn');
    }
}

function goBack() {
    uni.navigateBack({
        fail() {
            goOrder();
        }
    });
}

function goOrder() {
    navigateUser('/pages/order/index', true);
}

onMounted(() => {
    void loadOrder();
});
</script>

<style lang="scss" scoped>
.order-detail-page {
  min-height: 100vh;
  padding-bottom: 236rpx;
  background: #f7f1ea;
}

.order-detail-hero {
  position: relative;
  min-height: 472rpx;
  overflow: hidden;
  color: #ffffff;
  background: #172033;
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
.detail-action-row {
  display: flex;
  align-items: center;
}

.order-detail-nav {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 84rpx minmax(0, 1fr) minmax(148rpx, auto);
  gap: 16rpx;
  padding: 88rpx 28rpx 0;
}

.order-detail-back {
  width: 60rpx;
  min-width: 60rpx;
  height: 60rpx;
  min-height: 60rpx;
  padding: 0;
  color: #d94b34 !important;
  background: rgba(255, 255, 255, 0.9) !important;
  border-radius: 50% !important;
  box-shadow: none;
  font-size: 46rpx;
  line-height: 50rpx;
}

.order-detail-nav .uni-inline-bold {
  color: #ffffff;
  font-size: 34rpx;
  font-weight: 900;
  text-align: center;
}

.order-detail-nav .uni-inline-text {
  justify-self: end;
  max-width: 208rpx;
  padding: 8rpx 16rpx;
  overflow: hidden;
  color: #ffffff;
  background: rgba(255, 255, 255, 0.18);
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-detail-status {
  position: relative;
  z-index: 1;
  align-items: flex-start;
  flex-direction: column;
  padding: 48rpx 36rpx 40rpx;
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

.order-detail-status .uni-heading-2 {
  margin: 18rpx 0 0;
  font-size: 48rpx;
  font-weight: 900;
  line-height: 1.12;
}

.order-detail-status .uni-paragraph {
  margin: 10rpx 0 0;
  font-size: 26rpx;
  line-height: 1.45;
  opacity: 0.9;
}

.order-detail-body {
  display: grid;
  gap: 24rpx;
  padding: 24rpx 24rpx 0;
}

.order-info-card {
  padding: 30rpx;
  background: #ffffff;
  border: 1rpx solid #f0dfd6;
  border-radius: 44rpx;
  box-shadow: 0 32rpx 60rpx rgba(126, 76, 49, 0.09);
}

.order-info-card .uni-heading-3 {
  margin: 0 0 16rpx;
  color: #172033;
  font-size: 30rpx;
  font-weight: 900;
}

.review-pick-row {
  display: grid;
  grid-template-columns: 90rpx minmax(0, 1fr);
  gap: 16rpx;
  align-items: center;
  margin-top: 14rpx;
  padding: 16rpx;
  background: #fffaf6;
  border: 1rpx solid #f0dfd6;
  border-radius: 20rpx;
}

.review-pick-row.active {
  background: #fff1e9;
  border-color: #e85d3f;
}

.review-pick-thumb {
  width: 86rpx;
  height: 86rpx;
  background: #fff1e9 center / cover no-repeat;
  border-radius: 18rpx;
}

.review-pick-row .uni-inline-bold,
.review-pick-row .uni-inline-text {
  display: block;
}

.review-pick-row .uni-inline-bold {
  overflow: hidden;
  color: #172033;
  font-size: 27rpx;
  font-weight: 900;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.review-pick-row .uni-inline-text {
  margin-top: 6rpx;
  color: #8c6a58;
  font-size: 25rpx;
}

.star-row {
  display: flex;
  gap: 12rpx;
  margin: 18rpx 0;
}

.star-row text {
  color: #d9c8be;
  font-size: 58rpx;
  line-height: 1;
}

.star-row text.active {
  color: #f59e0b;
}

.review-image-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
}

.review-upload-thumb {
  position: relative;
  width: 112rpx;
  height: 112rpx;
  background: #fff1e9 center / cover no-repeat;
  border: 1rpx solid #f0dfd6;
  border-radius: 20rpx;
}

.review-upload-thumb button {
  position: absolute;
  top: -12rpx;
  right: -12rpx;
  display: grid;
  width: 42rpx;
  min-width: 42rpx;
  height: 42rpx;
  min-height: 42rpx;
  padding: 0;
  color: #ffffff !important;
  background: rgba(23, 32, 51, 0.72) !important;
  border-radius: 50% !important;
  box-shadow: none;
  font-size: 30rpx;
  line-height: 1;
  place-items: center;
}

.upload-image-btn[disabled] {
  opacity: 0.58;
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
  border-top: 1rpx solid #f0dfd6;
  box-shadow: 0 -14rpx 30rpx rgba(23, 32, 51, 0.12);
  backdrop-filter: blur(10rpx);
}

.detail-action-row button {
  flex: 1;
  min-height: 88rpx;
  color: #e85d3f !important;
  background: #fff5f1 !important;
  border: 1rpx solid #f2d6c4;
  border-radius: 28rpx !important;
  box-shadow: none;
  font-size: 26rpx;
  font-weight: 900;
}

.detail-action-row button.primary {
  color: #ffffff !important;
  background: #e85d3f !important;
}
</style>
