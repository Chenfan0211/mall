<template>
  <view class="page detail-page shop-page" data-m-page="detail">
    <view
      class="detail-hero"
      @touchstart="handleHeroPointerStart"
      @touchend="handleHeroPointerEnd"
      @mousedown="handleHeroPointerStart"
      @mouseup="handleHeroPointerEnd"
    >
      <swiper
        class="detail-carousel"
        :current="heroImageIndex"
        :autoplay="false"
        :circular="detailImages.length > 1"
        :interval="3000"
        :duration="500"
      >
        <swiper-item v-for="image in detailImages" :key="image">
          <view class="detail-slide" :style="backgroundImageStyle(image)" />
        </swiper-item>
      </swiper>
      <button class="uni-inline-bold detail-back" @click="goBack">‹</button>
      <button class="uni-inline-bold price-alert-btn" :class="{ subscribed: arrivalNoticeActive }" @click="noticeMe">
        {{ arrivalNoticeActive ? '已订阅到货' : '到货提醒' }}
      </button>
      <view v-if="detailImages.length > 1" class="detail-dots">
        <span class="uni-inline-text" v-for="(image, index) in detailImages" :key="image" :class="{ active: heroImageIndex === index }"></span>
      </view>
    </view>

    <view class="detail-price">
      <view>
        <span class="uni-inline-text detail-price-main">¥{{ selectedSku?.salePrice || '0.00' }}</span>
      </view>
      <view class="pickup-info">
        <b class="uni-inline-bold">{{ selectedSku && selectedSku.availableQty <= 0 ? '已售罄' : `剩余${selectedSku?.availableQty ?? 0}份` }}</b>
        <span class="uni-inline-text pickup-date">预计提货日 {{ productPickupText(selectedSku?.deliveryDate) }}</span>
      </view>
    </view>

    <view class="detail-card product-main-card">
      <h2 class="uni-heading-2">{{ productTitle }}</h2>
      <p class="uni-paragraph" v-if="productDesc">{{ productDesc }}</p>
      <view class="supplier-line">商品供应商 <span class="uni-inline-text">{{ supplierName }}</span></view>
      <view class="detail-meta-grid">
        <span class="uni-inline-text"><b class="uni-inline-bold">产地</b>{{ originPlace }}</span>
        <span class="uni-inline-text"><b class="uni-inline-bold">购买人数</b><em class="uni-inline-emphasis">{{ selectedSkuSoldQty }}</em>人</span>
      </view>
      <button class="uni-inline-bold detail-rank-card" @click="openRank">
        <em class="uni-inline-emphasis">榜单</em>
        <span class="uni-inline-text">自提点热卖榜</span>
        <b class="uni-inline-bold">第 3 名</b>
      </button>
    </view>

    <view class="detail-card">
      <h3 class="uni-heading-3">商品规格</h3>
      <view class="sku-grid">
        <view
          v-for="item in detail?.skus || []"
          :key="item.publishSkuId"
          class="sku-option"
          :class="{ disabled: item.availableQty <= 0, active: selectedPublishSkuId === item.publishSkuId }"
          @click="selectSku(item.publishSkuId, item.availableQty)"
        >
          <b class="uni-inline-bold">{{ item.skuName }}</b>
        </view>
      </view>
    </view>

    <view v-if="reviewStats.commentCount > 0" class="detail-card detail-review-section">
      <view class="detail-review-title">
        <h3 class="uni-heading-3">买家评价（{{ reviewStats.commentCount || 0 }}）</h3>
        <button @click="openReviews">全部评论 ›</button>
      </view>
      <view class="detail-review-summary">
        <view><strong class="uni-strong-text">{{ formatGoodRate(reviewStats.goodRatePercent) }}</strong><span class="uni-inline-text">好评率</span></view>
        <view><b class="uni-inline-bold">{{ reviewStats.recentSoldQty || 0 }}</b><em class="uni-inline-emphasis">近期已售</em></view>
        <view><b class="uni-inline-bold">{{ reviewStats.recentRepurchaseUserCount || 0 }}</b><em class="uni-inline-emphasis">近期回购用户</em></view>
      </view>
      <view v-if="reviewTags.length" class="detail-review-tags">
        <button v-for="item in reviewTags" :key="item.label">{{ item.label }} <em class="uni-inline-emphasis">{{ item.count || 0 }}</em></button>
      </view>
      <view v-if="reviewStats.commentCount > 0 && previewComment" class="detail-review-card preview">
        <view>
          <view class="detail-review-head">
            <span class="uni-inline-text detail-review-user">
              <span class="uni-inline-text detail-review-user-main">
                <span class="uni-inline-text detail-review-user-line">
                  <span class="uni-inline-text">用户 {{ previewComment.userId }}</span>
                  <span class="uni-inline-text detail-review-rebuy">{{ previewComment.createTime || '刚刚' }}</span>
                </span>
                <span class="uni-inline-text"><span class="uni-inline-text detail-stars">{{ stars(previewComment.score) }}</span><span class="uni-inline-text detail-review-satisfy"> {{ reviewSatisfyText(previewComment.score) }}</span></span>
              </span>
            </span>
          </view>
          <p class="uni-paragraph">{{ previewComment.content }}</p>
        </view>
        <button v-if="previewReviewImages.length" class="uni-inline-bold detail-review-preview-img" @click="previewReviewImage" aria-label="查看评价图片">
          <view class="detail-review-img" :style="backgroundImageStyle(reviewPreviewImage)" />
          <span class="uni-inline-text">{{ previewReviewImages.length }}</span>
        </button>
      </view>
    </view>

    <view v-if="purchaseRecords.length" class="detail-card detail-buyer-record-card">
      <h3 class="uni-heading-3">购买记录</h3>
      <view class="buyer-list">
        <view v-for="item in purchaseRecords" :key="`${item.userName}-${item.productName}-${item.skuName}-${item.createTime}`" class="buyer-row">
          <view class="buyer-avatar">单</view>
          <view>
            <b class="uni-inline-bold">{{ item.userName }}</b>
            <span class="uni-inline-text">{{ purchaseRecordText(item) }}</span>
          </view>
          <em class="uni-inline-emphasis">x{{ item.qty }}</em>
        </view>
      </view>
    </view>

    <view class="detail-card recommend-section">
      <h3 class="uni-heading-3">同类推荐 <span class="uni-inline-text">当前自提点可买</span></h3>
      <view class="recommend-grid">
        <view v-for="item in recommendProducts" :key="item.publishSkuId" class="recommend-card" @click="openProduct(item.productId)">
          <view class="recommend-img" :style="backgroundImageStyle(item.mainImageUrl)" />
          <b class="uni-inline-bold">{{ item.productName }}</b>
          <p class="uni-paragraph">{{ productSpecText(item) }}</p>
          <view class="recommend-sale-meta">
            <span class="uni-inline-text" v-if="Number(item.soldQty || 0) > 0">已售{{ item.soldQty }}</span>
            <span class="uni-inline-text"><b class="uni-inline-bold">{{ item.availableQty <= 0 ? '已售罄' : `剩余${item.availableQty}` }}</b></span>
          </view>
          <view class="recommend-tag-row">
            <span class="uni-inline-text recommend-date">提货日期 {{ productPickupText(item.deliveryDate) }}</span>
          </view>
          <view class="recommend-bottom">
            <view class="recommend-price-stack">
              <span class="uni-inline-text">¥{{ item.salePrice }}</span>
              <em class="uni-inline-emphasis" v-if="productOldPrice(item)">¥{{ productOldPrice(item) }}</em>
            </view>
            <button @click.stop="handleRecommendAdd(item)">
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M3.5 4.5h2.4L8 15.7h9.7l2.2-7.8H7.2"></path>
                <path d="M12 11h6"></path>
                <path d="M15 8v6"></path>
              </svg>
            </button>
          </view>
        </view>
      </view>
    </view>

    <view class="detail-bottom">
      <button class="uni-inline-bold cart-action" :disabled="!selectedSku || selectedSku.availableQty <= 0" @click="addCart">
        {{ selectedSku && selectedSku.availableQty <= 0 ? '已售罄' : '加入购物车' }}
      </button>
      <button v-if="selectedSku && selectedSku.availableQty <= 0" class="uni-inline-bold red" @click="noticeMe">到货提醒</button>
      <button v-else class="uni-inline-bold red" :disabled="!selectedSku" @click="buyNow">立即购买</button>
    </view>

    <UserToast />
  </view>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';

import UserToast from '@/components/UserToast.vue';
import {
    getProductDetail,
    getProductReviewStats,
    pageProductPurchaseRecords,
    pageComments,
    pageProducts,
    subscribeArrivalNotice,
    type UserCommentDTO,
    type UserProductCardDTO,
    type UserProductDetailDTO,
    type UserProductPurchaseRecordDTO,
    type UserProductReviewStatsDTO
} from '@/api/user';
import {
    addProductToCart,
    navigateUser,
    showUserToast,
    useUserState
} from '@/stores/userState';
import {
    fallbackProductImages,
    productPickupText,
    productSpecText,
    withProductImages
} from '@/utils/userFallbackData';
import { currentRouteQuery } from '@/utils/routeQuery';

const state = useUserState();
const productId = ref(0);
const detail = ref<UserProductDetailDTO>();
const reviewStats = ref<UserProductReviewStatsDTO>(zeroReviewStats());
const previewComments = ref<UserCommentDTO[]>([]);
const purchaseRecords = ref<UserProductPurchaseRecordDTO[]>([]);
const selectedPublishSkuId = ref<number | undefined>();
const arrivalNoticeActive = ref(false);
const heroImageIndex = ref(0);
const heroPointerStartX = ref<number | undefined>();
let heroAutoTimer: ReturnType<typeof setInterval> | undefined;
const selectedSku = computed(() => (detail.value?.skus || []).find((item) => item.publishSkuId === selectedPublishSkuId.value));
const productTitle = computed(() => detail.value?.product?.productName || '商品详情');
const supplierName = computed(() => detail.value?.product?.supplierName || '平台优选');
const originPlace = computed(() => detail.value?.product?.originPlace || '产地直采');
const productDesc = computed(() => selectedSku.value?.skuName || '');
const detailImages = computed(() => normalizeDetailImages(detail.value?.product?.imageJson, detail.value?.product?.mainImageUrl));
const detailImage = computed(() => detailImages.value[heroImageIndex.value] || detailImages.value[0] || fallbackProductImages[0]);
const previewComment = computed(() => previewComments.value[0]);
const previewReviewImages = computed(() => (previewComment.value ? reviewImages(previewComment.value) : []));
const reviewPreviewImage = computed(() => previewReviewImages.value[0] || fallbackProductImages[1] || detailImage.value);
const reviewTags = computed(() => (reviewStats.value.tags || []).filter((item) => Number(item.count || 0) > 0));
const selectedSkuSoldQty = computed(() => Number(reviewStats.value.recentSoldQty || 0));
const recommendProducts = ref<UserProductCardDTO[]>([]);

function zeroReviewStats(): UserProductReviewStatsDTO {
    return {
        commentCount: 0,
        goodRatePercent: 0,
        imageReviewCount: 0,
        recentSoldQty: 0,
        recentRepurchaseUserCount: 0,
        tags: [
            { label: '新鲜', count: 0 },
            { label: '划算', count: 0 },
            { label: '提货方便', count: 0 }
        ]
    };
}

function normalizeDetailImages(imageJson?: string, mainImageUrl?: string) {
    const images: string[] = [];
    const pushImage = (url?: unknown) => {
        if (typeof url === 'string' && url.trim() && !images.includes(url.trim())) {
            images.push(url.trim());
        }
    };

    if (imageJson) {
        try {
            const parsed = JSON.parse(imageJson) as unknown;
            if (Array.isArray(parsed)) {
                parsed.forEach(pushImage);
            }
        } catch {
            pushImage(imageJson);
        }
    }
    pushImage(mainImageUrl);
    if (!images.length) {
        pushImage(fallbackProductImages[0]);
    }
    return images;
}

function resetHeroImageIndex() {
    heroImageIndex.value = 0;
}

async function resetHeroCarousel() {
    resetHeroImageIndex();
    await nextTick();
    startHeroAutoPlay();
}

function stopHeroAutoPlay() {
    if (heroAutoTimer) {
        clearInterval(heroAutoTimer);
        heroAutoTimer = undefined;
    }
}

function startHeroAutoPlay() {
    stopHeroAutoPlay();
    if (detailImages.value.length <= 1) {
        return;
    }
    heroAutoTimer = setInterval(() => {
        if (detailImages.value.length <= 1) {
            stopHeroAutoPlay();
            return;
        }
        heroImageIndex.value = (heroImageIndex.value + 1) % detailImages.value.length;
    }, 3000);
}

function normalizePointerClientX(event: TouchEvent | MouseEvent) {
    if ('changedTouches' in event && event.changedTouches.length) {
        return event.changedTouches[0].clientX;
    }
    if ('touches' in event && event.touches.length) {
        return event.touches[0].clientX;
    }
    return 'clientX' in event ? event.clientX : 0;
}

async function loadDetail() {
    if (!productId.value) {
        await loadFirstAvailableProduct();
        return;
    }
    try {
        detail.value = await getProductDetail(productId.value, { cityId: state.city.id, stationId: state.station.id }, { silent: true });
        if (!detail.value?.product || !detail.value.skus?.length) {
            clearDetailState();
            return;
        }
        await resetHeroCarousel();
        selectedPublishSkuId.value = detail.value.skus?.find((item) => item.availableQty > 0)?.publishSkuId || detail.value.skus?.[0]?.publishSkuId;
        if (detail.value.favoriteFlag === 1) {
            state.favorites.add(productId.value);
        }
        arrivalNoticeActive.value = detail.value.arrivalNoticeFlag === 1;
        if (arrivalNoticeActive.value) {
            state.notices.add(productId.value);
        } else {
            state.notices.delete(productId.value);
        }
    } catch {
        clearDetailState();
        console.info('用户端商品详情接口不可用，详情页展示空状态');
        return;
    }
    const realProductId = detail.value?.product?.id || productId.value;
    await loadReviewStats(realProductId);
    await loadPreviewComments(realProductId);
    await loadPurchaseRecords(realProductId);
    await loadRecommendProducts(realProductId);
}

async function loadFirstAvailableProduct() {
    try {
        const page = await pageProducts(
            {
                pageNum: 1,
                pageSize: 1,
                cityId: state.city.id,
                stationId: state.station.id,
                mergeSku: true
            },
            { silent: true }
        );
        const first = page?.list?.[0];
        if (!first?.productId) {
            clearDetailState();
            return;
        }
        productId.value = Number(first.productId);
        await loadDetail();
    } catch {
        clearDetailState();
    }
}

function clearDetailState() {
    detail.value = undefined;
    selectedPublishSkuId.value = undefined;
    arrivalNoticeActive.value = false;
    reviewStats.value = zeroReviewStats();
    previewComments.value = [];
    purchaseRecords.value = [];
    recommendProducts.value = [];
    void resetHeroCarousel();
}

async function loadReviewStats(id: number) {
    if (!id) {
        reviewStats.value = zeroReviewStats();
        return;
    }
    try {
        const stats = await getProductReviewStats(id, { cityId: state.city.id, stationId: state.station.id }, { silent: true });
        reviewStats.value = {
            commentCount: Number(stats.commentCount || 0),
            goodRatePercent: stats.goodRatePercent || 0,
            imageReviewCount: Number(stats.imageReviewCount || 0),
            recentSoldQty: Number(stats.recentSoldQty || 0),
            recentRepurchaseUserCount: Number(stats.recentRepurchaseUserCount || 0),
            tags: normalizeReviewTags(stats.tags)
        };
    } catch {
        reviewStats.value = zeroReviewStats();
        console.info('用户端商品评价统计接口不可用，已展示零值统计');
    }
}

async function loadPreviewComments(id: number) {
    if (!id) {
        previewComments.value = [];
        return;
    }
    try {
        const page = await pageComments(
            {
                pageNum: 1,
                pageSize: 1,
                productId: id,
                cityId: state.city.id,
                stationId: state.station.id,
                sortField: 'latest',
                sortOrder: 'desc'
            },
            { silent: true }
        );
        previewComments.value = page.list || [];
    } catch {
        previewComments.value = [];
        console.info('用户端商品评价预览接口不可用，已隐藏评价预览');
    }
}

async function loadPurchaseRecords(id: number) {
    if (!id) {
        purchaseRecords.value = [];
        return;
    }
    try {
        const page = await pageProductPurchaseRecords(
            id,
            {
                pageNum: 1,
                pageSize: 3,
                cityId: state.city.id,
                stationId: state.station.id
            },
            { silent: true }
        );
        purchaseRecords.value = page.list || [];
    } catch {
        purchaseRecords.value = [];
        console.info('用户端商品购买记录接口不可用，已隐藏购买记录');
    }
}

async function loadRecommendProducts(currentProductId: number) {
    try {
        const page = await pageProducts(
            {
                pageNum: 1,
                pageSize: 6,
                cityId: state.city.id,
                stationId: state.station.id,
                mergeSku: true
            },
            { silent: true }
        );
        recommendProducts.value = withProductImages(page?.list || [])
            .filter((item) => Number(item.productId) !== Number(currentProductId))
            .slice(0, 4);
    } catch {
        recommendProducts.value = [];
    }
}

function normalizeReviewTags(tags?: UserProductReviewStatsDTO['tags']) {
    const source = Array.isArray(tags) ? tags : [];
    return source
        .map((item) => ({
            label: item.label,
            count: Number(item.count || 0)
        }))
        .filter((item) => item.count > 0);
}

function selectSku(id: number, availableQty: number) {
    if (availableQty <= 0) {
        showUserToast('该规格已售罄，可订阅到货提醒', 'warn');
        return;
    }
    selectedPublishSkuId.value = id;
}

function handleHeroPointerStart(event: TouchEvent | MouseEvent) {
    heroPointerStartX.value = normalizePointerClientX(event);
}

function handleHeroPointerEnd(event: TouchEvent | MouseEvent) {
    if (heroPointerStartX.value === undefined || detailImages.value.length <= 1) {
        heroPointerStartX.value = undefined;
        return;
    }
    const distance = normalizePointerClientX(event) - heroPointerStartX.value;
    heroPointerStartX.value = undefined;
    if (Math.abs(distance) < 40) {
        return;
    }
    const direction = distance < 0 ? 1 : -1;
    const length = detailImages.value.length;
    heroImageIndex.value = (heroImageIndex.value + direction + length) % length;
}

function requireAuth() {
    if (state.authenticated) {
        return true;
    }
    state.afterLoginUrl = `/pages/product/detail?id=${productId.value}`;
    showUserToast('请先登录，登录后可加入购物车', 'warn');
    navigateUser('/pages/login/index');
    return false;
}

function skuToProduct(): UserProductCardDTO | undefined {
    if (!selectedSku.value || !detail.value?.product) {
        return undefined;
    }
    return {
        publishSkuId: selectedSku.value.publishSkuId,
        periodId: selectedSku.value.periodId,
        productId: detail.value.product.id,
        skuId: selectedSku.value.skuId,
        productName: detail.value.product.productName,
        skuName: selectedSku.value.skuName,
        mainImageUrl: detail.value.product.mainImageUrl,
        saleSpecText: selectedSku.value.saleSpecText,
        salePrice: selectedSku.value.salePrice,
        limitQty: selectedSku.value.limitQty,
        minBuyQty: selectedSku.value.minBuyQty,
        plannedStockQty: selectedSku.value.availableQty + selectedSkuSoldQty.value,
        soldQty: selectedSkuSoldQty.value,
        lockedQty: 0,
        availableQty: selectedSku.value.availableQty,
        deliveryDate: selectedSku.value.deliveryDate
    };
}

function addCart() {
    if (!requireAuth()) {
        return;
    }
    const product = skuToProduct();
    if (!product || product.availableQty <= 0) {
        return;
    }
    addProductToCart(product);
}

function buyNow() {
    addCart();
    if (state.authenticated) {
        navigateUser('/pages/checkout/index');
    }
}

function handleRecommendAdd(item: UserProductCardDTO) {
    if (!requireAuth()) {
        return;
    }
    addProductToCart(item);
}

function productOldPrice(item: UserProductCardDTO) {
    const value = Number(item.salePrice || 0);
    if (!Number.isFinite(value) || value <= 0) {
        return '';
    }
    return (value * 1.25).toFixed(2);
}

function formatGoodRate(value: string | number) {
    const numberValue = Number(value || 0);
    if (!Number.isFinite(numberValue) || numberValue <= 0) {
        return '0%';
    }
    return `${numberValue.toFixed(1)}%`;
}

function backgroundImageStyle(url?: string) {
    return {
        backgroundImage: `url("${url || fallbackProductImages[0]}")`
    };
}

async function noticeMe() {
    if (!productId.value) {
        return;
    }
    if (!state.authenticated) {
        state.afterLoginUrl = `/pages/product/detail?id=${productId.value}`;
        showUserToast('请先登录，登录后才能订阅到货提醒', 'warn');
        navigateUser('/pages/login/index');
        return;
    }
    if (arrivalNoticeActive.value) {
        showUserToast('到货提醒已开启');
        return;
    }
    try {
        await subscribeArrivalNotice(productId.value, {
            cityId: state.city.id,
            stationId: state.station.id,
            skuId: selectedSku.value?.skuId
        });
        arrivalNoticeActive.value = true;
        state.notices.add(productId.value);
        showUserToast('到货提醒已开启');
    } catch (error) {
        console.info('订阅到货提醒失败', error);
        showUserToast('订阅失败，请稍后重试', 'warn');
    }
}

function reviewImages(item: UserCommentDTO) {
    if (!item.imageJson) {
        return [];
    }
    try {
        const parsed = JSON.parse(item.imageJson) as string[];
        return Array.isArray(parsed) ? parsed.filter(Boolean).slice(0, 9) : [];
    } catch {
        return [];
    }
}

function stars(value: number) {
    return '★★★★★'.slice(0, Math.max(1, Math.min(5, Number(value || 5))));
}

function reviewSatisfyText(value: number) {
    if (Number(value || 0) >= 5) {
        return '非常满意';
    }
    if (Number(value || 0) >= 4) {
        return '满意';
    }
    return '需要跟进';
}

function purchaseRecordText(item: UserProductPurchaseRecordDTO) {
    return [item.productName, item.skuName].filter(Boolean).join(' · ');
}

function previewReviewImage() {
    if (!previewReviewImages.value.length) {
        return;
    }
    uni.previewImage({
        urls: previewReviewImages.value,
        current: reviewPreviewImage.value
    });
}

function openReviews() {
    const realProductId = detail.value?.product?.id || productId.value;
    uni.navigateTo({ url: `/pages/product/reviews?productId=${realProductId}` });
}

function openRank() {
    navigateUser('/pages/rank/index');
}

function openProduct(id: number) {
    navigateUser(`/pages/product/detail?id=${id}`, true);
}

function goBack() {
    uni.navigateBack({
        fail() {
            navigateUser('/pages/home/index', true);
        }
    });
}

onMounted(() => {
    const query = currentRouteQuery();
    productId.value = Number(query.id || query.productId || 0);
    void loadDetail();
});

onBeforeUnmount(() => {
    stopHeroAutoPlay();
});
</script>

<style lang="scss" scoped>
.detail-page {
  min-height: 100vh;
  padding: 0 0 160rpx;
  overflow-x: hidden;
  background: $c-bg;
}

.detail-hero {
  position: relative;
  height: 504rpx;
  overflow: hidden;
  background: #fff3ea;
}

.detail-carousel,
.detail-slide {
  width: 100%;
  height: 100%;
}

.detail-slide {
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.detail-back,
.price-alert-btn {
  position: absolute;
  top: 52rpx;
  z-index: 2;
  min-height: 62rpx;
  color: $c-text !important;
  background: rgba(255, 255, 255, 0.94) !important;
  box-shadow: 0 8rpx 18rpx rgba(15, 23, 42, 0.18);
}

.detail-back {
  left: 22rpx;
  width: 68rpx;
  min-width: 68rpx;
  padding: 0;
  border-radius: 50% !important;
  font-size: 54rpx;
  line-height: 56rpx;
}

.price-alert-btn {
  right: 22rpx;
  padding: 0 22rpx;
  border-radius: 999rpx !important;
  font-size: 26rpx;
  font-weight: 900;
}

.price-alert-btn.subscribed {
  color: $c-primary !important;
}

.detail-dots {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 14rpx;
  z-index: 2;
  display: flex;
  justify-content: center;
  gap: 8rpx;
}

.detail-dots .uni-inline-text {
  width: 14rpx;
  height: 14rpx;
  background: rgba(255, 255, 255, 0.52);
  border-radius: 999rpx;
  box-shadow: 0 2rpx 8rpx rgba(15, 23, 42, 0.2);
}

.detail-dots .uni-inline-text.active {
  width: 36rpx;
  background: #ffffff;
}

.detail-price {
  display: grid;
  grid-template-columns: 264rpx minmax(0, 1fr);
  align-items: end;
  gap: 24rpx;
  margin: 0;
  padding: 24rpx 36rpx 28rpx;
  color: #ffffff;
  background: $c-primary;
  border-radius: 0 0 36rpx 36rpx;
  box-shadow: none;
}

.detail-price-main {
  color: #ffffff;
  font-size: 60rpx;
  font-weight: 900;
  line-height: 1;
}

.pickup-info {
  display: grid;
  justify-items: end;
  gap: 10rpx;
  color: #ffffff;
  text-align: right;
}

.pickup-info .uni-inline-bold {
  color: #ffffff;
  font-size: 28rpx;
}

.pickup-date {
  display: inline-flex;
  align-items: center;
  padding: 8rpx 16rpx;
  color: #ffffff;
  background: rgba(255, 255, 255, 0.18);
  border-radius: 999rpx;
  font-size: 25rpx;
  font-weight: 800;
  white-space: nowrap;
}

.detail-card {
  margin: 20rpx 12rpx 0;
  padding: 24rpx;
  background: #ffffff;
  border: 1rpx solid $c-line;
  border-radius: 24rpx;
  box-shadow: 0 10rpx 24rpx rgba(126, 76, 49, 0.07);
}

.detail-card .uni-heading-2,
.detail-card .uni-heading-3 {
  margin: 0;
  color: $c-text;
  font-weight: 900;
}

.detail-card .uni-heading-2 {
  font-size: 36rpx;
  line-height: 1.22;
}

.detail-card .uni-heading-3 {
  font-size: 30rpx;
}

.detail-card .uni-paragraph {
  margin: 12rpx 0 0;
  color: $c-muted;
  font-size: 26rpx;
  line-height: 1.5;
}

.supplier-line,
.detail-meta-grid,
.detail-rank-card,
.sku-grid,
.detail-review-title,
.detail-review-summary,
.detail-review-tags,
.detail-review-head,
.buyer-row,
.recommend-bottom,
.detail-bottom {
  display: flex;
  align-items: center;
}

.supplier-line {
  justify-content: space-between;
  margin-top: 18rpx;
  padding: 14rpx 16rpx;
  color: $c-muted;
  background: #fff8f2;
  border-radius: 18rpx;
  font-size: 26rpx;
}

.supplier-line .uni-inline-text {
  color: $c-text;
  font-weight: 900;
}

.detail-meta-grid {
  gap: 12rpx;
  margin-top: 14rpx;
}

.detail-meta-grid .uni-inline-text {
  flex: 1;
  padding: 16rpx;
  color: $c-muted;
  background: #fff7f1;
  border-radius: 18rpx;
  font-size: 25rpx;
}

.detail-meta-grid .uni-inline-bold {
  display: block;
  margin-bottom: 6rpx;
  color: $c-text;
  font-size: 26rpx;
}

.detail-meta-grid .uni-inline-emphasis {
  color: $c-primary;
  font-style: normal;
  font-weight: 900;
}

.detail-rank-card {
  justify-content: space-between;
  gap: 12rpx;
  width: 100%;
  min-height: 70rpx;
  margin-top: 16rpx;
  padding: 0 18rpx;
  color: $c-text !important;
  background: #fff1da !important;
  border: 0;
  border-radius: 18rpx !important;
  box-shadow: none;
}

.detail-rank-card .uni-inline-emphasis {
  color: $c-primary;
  font-style: normal;
  font-weight: 900;
}

.detail-rank-card .uni-inline-text {
  flex: 1;
  text-align: left;
}

.sku-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16rpx;
  margin-top: 18rpx;
}

.sku-option {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 76rpx;
  padding: 12rpx 14rpx;
  color: $c-muted;
  background: #fffaf6;
  border: 1rpx solid $c-line;
  border-radius: 28rpx;
  text-align: center;
}

.sku-option.active {
  color: $c-primary-ink;
  background: $c-primary-soft;
  border-color: $c-primary;
  box-shadow: 0 16rpx 36rpx rgba(232, 93, 63, 0.12);
}

.sku-option.disabled {
  background: #f4f5f7;
  border-color: #e4e7ec;
  opacity: 0.56;
}

.sku-option .uni-inline-bold {
  display: block;
  overflow: hidden;
  width: 100%;
  text-overflow: ellipsis;
  font-size: 26rpx;
  line-height: 1.28;
  white-space: normal;
  word-break: break-word;
}

.detail-review-title {
  align-items: center;
  gap: 16rpx;
  justify-content: space-between;
}

.detail-review-title .uni-heading-3 {
  min-width: 0;
}

.detail-review-title button,
.detail-review-title uni-button {
  flex-shrink: 0;
  margin-left: auto;
  margin-right: 0;
  min-height: 48rpx;
  padding: 0;
  color: $c-primary !important;
  background: transparent !important;
  font-size: 26rpx;
  white-space: nowrap;
  box-shadow: none;
}

.detail-review-summary {
  gap: 12rpx;
  margin-top: 18rpx;
}

.detail-review-summary view {
  flex: 1;
  padding: 16rpx 8rpx;
  background: #fff7f1;
  border-radius: 18rpx;
  text-align: center;
}

.detail-review-summary .uni-strong-text,
.detail-review-summary .uni-inline-bold {
  display: block;
  color: $c-primary;
  font-size: 30rpx;
  font-weight: 900;
}

.detail-review-summary .uni-small-text,
.detail-review-summary .uni-inline-text,
.detail-review-summary .uni-inline-emphasis {
  color: $c-muted;
  font-size: 26rpx;
  font-style: normal;
}

.detail-review-tags {
  align-items: flex-start;
  flex-wrap: wrap;
  justify-content: flex-start;
  column-gap: 8rpx;
  row-gap: 8rpx;
  margin-top: 16rpx;
}

.detail-review-tags button,
.detail-review-tags uni-button {
  flex-shrink: 0;
  margin: 0;
  min-height: 48rpx;
  padding: 0 12rpx;
  color: #744b39 !important;
  background: #fff5ef !important;
  border: 1rpx solid #f2dfd4;
  border-radius: 999rpx !important;
  font-size: 25rpx;
  box-shadow: none;
}

.detail-review-card {
  display: flex;
  align-items: stretch;
  gap: 14rpx;
  margin-top: 16rpx;
  padding: 16rpx;
  background: #fffaf6;
  border-radius: 18rpx;
}

.detail-review-card > view {
  flex: 1;
  min-width: 0;
}

.detail-review-card .uni-paragraph {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.detail-review-head {
  justify-content: space-between;
  gap: 12rpx;
  color: $c-muted;
  font-size: 25rpx;
}

.detail-review-user {
  color: $c-text;
  font-weight: 900;
}

.detail-review-user-main,
.detail-review-user-line {
  display: grid;
  gap: 4rpx;
}

.detail-review-user-line {
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
}

.detail-review-rebuy,
.detail-review-satisfy {
  color: $c-muted;
  font-size: 26rpx;
  font-weight: 700;
}

.detail-stars {
  color: #f5a524;
}

.detail-review-preview-img {
  position: relative;
  width: 118rpx;
  min-width: 118rpx;
  height: 118rpx;
  min-height: 118rpx;
  padding: 0;
  overflow: hidden;
  background: #fff3ea !important;
  border-radius: 16rpx !important;
  box-shadow: none;
}

.detail-review-img {
  display: block;
  width: 100%;
  height: 100%;
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.detail-review-preview-img .uni-inline-text {
  position: absolute;
  right: 8rpx;
  bottom: 8rpx;
  display: grid;
  min-width: 40rpx;
  height: 40rpx;
  padding: 0 8rpx;
  color: #ffffff;
  background: rgba(23, 32, 51, 0.62);
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
  place-items: center;
}

.buyer-list {
  display: grid;
  gap: 14rpx;
  margin-top: 18rpx;
}

.buyer-row {
  gap: 14rpx;
  padding: 14rpx;
  color: $c-muted;
  background: #fffaf6;
  border-radius: 18rpx;
  font-size: 25rpx;
}

.buyer-avatar {
  display: grid;
  width: 52rpx;
  min-width: 52rpx;
  height: 52rpx;
  color: #ffffff;
  background: $c-primary;
  border-radius: 50%;
  font-weight: 900;
  place-items: center;
}

.buyer-row view:nth-child(2) {
  flex: 1;
  min-width: 0;
}

.buyer-row .uni-inline-bold {
  display: block;
  margin-bottom: 4rpx;
  color: $c-text;
}

.buyer-row .uni-inline-text {
  display: block;
  overflow: hidden;
  color: $c-muted;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.buyer-row .uni-inline-emphasis {
  flex-shrink: 0;
  color: $c-primary;
  font-style: normal;
  font-weight: 900;
}

.recommend-section .uni-heading-3 {
  display: flex;
  justify-content: space-between;
}

.recommend-section .uni-heading-3 .uni-inline-text {
  color: $c-muted;
  font-size: 25rpx;
  font-weight: 600;
}

.recommend-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14rpx;
  margin-top: 18rpx;
}

.recommend-card {
  min-width: 0;
  padding: 14rpx;
  background: #fffaf6;
  border: 1rpx solid #f1dfd4;
  border-radius: 20rpx;
}

.recommend-img {
  width: 100%;
  height: 136rpx;
  border-radius: 16rpx;
  background: #fff4eb;
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.recommend-card .uni-inline-bold,
.recommend-card .uni-paragraph {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recommend-card .uni-inline-bold {
  margin-top: 12rpx;
  color: $c-text;
  font-size: 25rpx;
}

.recommend-card .uni-paragraph {
  margin: 6rpx 0 0;
  color: $c-muted;
  font-size: 26rpx;
}

.recommend-sale-meta,
.recommend-tag-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8rpx;
  margin-top: 10rpx;
}

.recommend-sale-meta .uni-inline-text,
.recommend-date {
  display: inline-flex;
  align-items: center;
  min-height: 40rpx;
  padding: 4rpx 12rpx;
  color: #4d7465;
  background: #f1faf4;
  border: 1rpx solid rgba(31, 138, 112, 0.18);
  border-radius: 999rpx;
  font-size: 25rpx;
  font-weight: 800;
  white-space: nowrap;
}

.recommend-sale-meta .uni-inline-bold {
  margin: 0;
  color: $c-info;
  font-size: inherit;
}

.recommend-date {
  max-width: 100%;
  color: #9d4b2f;
  background: #fff4eb;
  border-color: #f3d4c1;
  overflow: hidden;
  text-overflow: ellipsis;
}

.recommend-bottom {
  justify-content: space-between;
  gap: 8rpx;
  margin-top: 10rpx;
}

.recommend-price-stack {
  min-width: 0;
}

.recommend-price-stack .uni-inline-text {
  display: block;
  color: $c-price;
  font-size: 30rpx;
  font-weight: 900;
}

.recommend-price-stack .uni-inline-emphasis {
  display: block;
  margin-top: 2rpx;
  color: #b9a89e;
  font-size: 26rpx;
  font-style: normal;
  font-weight: 800;
  text-decoration: line-through;
}

.recommend-bottom button {
  display: grid;
  width: 54rpx;
  min-width: 54rpx;
  height: 54rpx;
  min-height: 54rpx;
  padding: 0;
  background: $c-price !important;
  border-radius: 50% !important;
  place-items: center;
}

.recommend-bottom svg {
  width: 30rpx;
  height: 30rpx;
  fill: none;
  stroke: #ffffff;
  stroke-width: 2.2;
}

.detail-bottom {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 20;
  gap: 0;
  width: 100%;
  max-width: 390px;
  min-height: calc(144rpx + env(safe-area-inset-bottom));
  margin: 0 auto;
  padding: 20rpx 24rpx calc(20rpx + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.98);
  border-top: 1rpx solid $c-line;
  box-shadow: 0 -14rpx 30rpx rgba(23, 32, 51, 0.12);
}

.detail-bottom button {
  flex: 1;
  min-height: 100rpx;
  font-size: 34rpx;
  font-weight: 900;
}

.detail-bottom .cart-action {
  color: #ffffff !important;
  background: $c-primary !important;
  border-radius: 999rpx 0 0 999rpx !important;
}

.detail-bottom .red {
  color: #ffffff !important;
  background: $c-price !important;
  border-radius: 0 999rpx 999rpx 0 !important;
}

.detail-bottom button[disabled] {
  opacity: 0.56;
}
</style>
