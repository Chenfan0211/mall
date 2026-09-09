<template>
  <view class="service-page shop-page station-apply-page" data-m-page="stationApply">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">团长申请</b>
        <span class="uni-inline-text">审核状态</span>
      </view>
    </view>

    <view class="service-list">
      <view class="mine-card">
        <h3 class="uni-heading-3">申请类型</h3>
        <view class="apply-type-grid">
          <view class="apply-type-card" :class="{ active: applyType === 1 }" @click="applyType = 1">
            <b class="uni-inline-bold">团长身份</b>
            <span class="uni-inline-text">{{ applyType === 1 ? '已选择' : '可选择' }}</span>
          </view>
          <view class="apply-type-card" :class="{ active: applyType === 2 }" @click="applyType = 2">
            <b class="uni-inline-bold">自提点服务</b>
            <span class="uni-inline-text">{{ applyType === 2 ? '已选择' : '可选择' }}</span>
          </view>
        </view>
      </view>

      <view class="mine-card">
        <h3 class="uni-heading-3">申请信息</h3>
        <view class="apply-station-form">
          <label>
            姓名
            <input v-model="contactName" aria-label="姓名" />
          </label>
          <label>
            手机号
            <input v-model="contactMobile" aria-label="手机号" />
          </label>
          <label>
            备注
            <textarea v-model="applyReason" maxlength="120" aria-label="备注" />
          </label>
          <label>
            门店名称
            <input v-model="storeName" aria-label="门店名称" />
          </label>
          <label>
            地址
            <textarea v-model="storeAddress" class="compact-address" maxlength="120" aria-label="地址" />
          </label>
        </view>
        <view v-if="latestApply?.status === 10" class="apply-locked-note">审核中，资料已提交。</view>
      </view>

      <view v-if="latestApply" class="mine-card">
        <h3 class="uni-heading-3">审核状态</h3>
        <view class="apply-status-list">
          <view class="apply-status-card" :class="statusClass(latestApply.status)">
            <b class="uni-inline-bold">{{ statusText(latestApply.status) }}</b>
            <span class="uni-inline-text">{{ latestApply.applyNo }}</span>
            <span class="uni-inline-text">{{ applyTypeText(latestApply.applyType) }} · {{ latestApply.rejectReason || latestApply.applyReason || '资料已提交，等待平台审核。' }}</span>
          </view>
        </view>
      </view>

      <view v-if="historyList.length > 0" class="mine-card">
        <h3 class="uni-heading-3">申请历史</h3>
        <view class="apply-history-list">
          <view
            v-for="item in historyList"
            :key="item.id"
            class="apply-status-card"
            :class="statusClass(item.status)"
          >
            <b class="uni-inline-bold">{{ statusText(item.status) }} · {{ applyTypeText(item.applyType) }}</b>
            <span class="uni-inline-text">{{ item.applyNo }} · {{ formatTime(item.createTime) }}</span>
            <span class="uni-inline-text">{{ item.rejectReason || item.applyReason || '资料已提交。' }}</span>
          </view>
        </view>
      </view>

      <view class="detail-action-row">
        <button class="uni-inline-bold plain" @click="goMine">返回</button>
        <button class="uni-inline-bold primary" @click="submitApply">提交团长申请</button>
      </view>
    </view>
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';

import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import { getLatestStationApply, pageStationApplies, submitStationApply, type UserStationApplyDTO } from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';

const state = useUserState();
const applyType = ref(1);
const contactName = ref(state.user.nickname);
const contactMobile = ref(state.user.mobile);
const applyReason = ref('有固定营业时间，可承担社区团购自提服务。');
const storeName = ref(state.station.name || '社区便民服务点');
const storeAddress = ref(state.station.address || '');
const latestApply = ref<UserStationApplyDTO | null>(null);
const historyList = ref<UserStationApplyDTO[]>([]);

async function loadData() {
    try {
        latestApply.value = await getLatestStationApply({ cityId: state.city.id }, { silent: true });
        const page = await pageStationApplies({ pageNum: 1, pageSize: 20, cityId: state.city.id }, { silent: true });
        historyList.value = page?.list || [];
    } catch (error) {
        latestApply.value = null;
        historyList.value = [];
        console.info('团长申请接口加载失败，已展示空申请记录', error);
    }
}

async function submitApply() {
    if (!contactName.value.trim() || !/^1\d{10}$/.test(contactMobile.value.trim()) || !storeName.value.trim() || !storeAddress.value.trim()) {
        showUserToast('请填写联系人、手机号、门店名称和地址', 'warn');
        return;
    }
    try {
        await submitStationApply({
            cityId: state.city.id,
            stationId: state.station.id,
            applyType: applyType.value,
            contactName: contactName.value.trim(),
            contactMobile: contactMobile.value.trim(),
            storeName: storeName.value.trim(),
            storeAddress: storeAddress.value.trim(),
            applyReason: applyReason.value.trim()
        });
        showUserToast('团长申请已提交');
        await loadData();
    } catch (error) {
        console.info('提交团长申请失败', error);
        showUserToast('提交失败，请稍后重试', 'warn');
    }
}

function applyTypeText(type?: number) {
    return type === 2 ? '自提点服务' : '团长身份';
}

function statusText(status?: number) {
    const map: Record<number, string> = {
        10: '审核中',
        20: '已通过',
        30: '已驳回',
        40: '已取消'
    };
    return status ? map[status] || '未知状态' : '未知状态';
}

function statusClass(status?: number) {
    return {
        success: status === 20,
        warning: status === 30 || status === 40
    };
}

function formatTime(value?: string) {
    return value ? value.replace('T', ' ').slice(0, 16) : '--';
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

onMounted(() => {
    void loadData();
});
</script>

<style lang="scss" scoped>
.station-apply-page {
  background: #f7f1ea;
}

.apply-station-form {
  display: grid;
  gap: 14rpx;
}

.apply-station-form label {
  display: grid;
  gap: 10rpx;
  min-width: 0;
  color: #6b5a50;
  font-size: 26rpx;
  font-weight: 900;
}

.apply-station-form input,
.apply-station-form textarea,
.apply-station-form :deep(uni-input),
.apply-station-form :deep(uni-textarea) {
  width: 100%;
  max-width: 100%;
  min-width: 0;
}

.apply-station-form textarea,
.apply-station-form :deep(uni-textarea) {
  min-height: 128rpx;
}

.apply-locked-note {
  width: fit-content;
  min-height: 36rpx;
  margin-top: 16rpx;
  padding: 0 12rpx;
  color: #e85d3f;
  background: #fff1e9;
  border-radius: 999rpx;
  font-size: 26rpx;
  font-weight: 900;
  line-height: 36rpx;
}

.apply-history-list {
  display: grid;
  gap: 14rpx;
}
</style>
