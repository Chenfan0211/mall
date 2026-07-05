<template>
  <view class="service-page shop-page" data-m-page="messages">
    <view class="service-head dark">
      <view class="order-nav">
        <button class="order-back" @click="goMine">‹</button>
        <b>站内消息</b>
        <span>{{ unreadCount }}条未读</span>
      </view>
    </view>

    <view class="message-list">
      <view class="message-category-strip">
        <button
          v-for="item in categories"
          :key="item"
          :class="{ active: activeCategory === item }"
          @click="activeCategory = item"
        >
          {{ item }}
        </button>
      </view>

      <button class="message-read-all" @click="readAll">全部已读</button>

      <view
        v-for="item in filteredMessages"
        :key="item.id"
        class="message-item"
        :class="{ unread: item.readStatus !== 1 }"
        @click="openMessage(item)"
      >
        <view class="message-row-top">
          <em>{{ displayCategory(item) }}</em>
          <span>{{ formatTime(item.createTime) }}</span>
        </view>
        <b>{{ item.title }}</b>
        <span>{{ item.bizNo ? `业务单号 ${item.bizNo}` : '系统通知' }}</span>
        <view class="message-actions-row">
          <span>{{ item.bizNo ? '查看详情' : '仅记录通知' }}</span>
          <button @click.stop="markRead(item)">{{ item.readStatus === 1 ? '已读' : '标记已读' }}</button>
        </view>
      </view>

      <EmptyActionCard
        v-if="!loading && filteredMessages.length === 0"
        title="暂无该类消息"
        sub="订单、售后和系统消息会从后端接口同步展示。"
        icon="信"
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
import {
    markAllMessagesReadApi,
    markMessageReadApi,
    pageMessages,
    type UserMessageDTO
} from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';

const state = useUserState();
const activeCategory = ref('全部');
const categories = ['全部', '订单', '售后', '系统'];
const messages = ref<UserMessageDTO[]>([]);
const loading = ref(false);
const filteredMessages = computed(() =>
    activeCategory.value === '全部'
        ? messages.value
        : messages.value.filter((item) => displayCategory(item) === activeCategory.value)
);
const unreadCount = computed(() => filteredMessages.value.filter((item) => item.readStatus !== 1).length);

function displayCategory(item: UserMessageDTO) {
    const type = String(item.bizType || '').toUpperCase();
    if (type.includes('ORDER') || type.includes('PICKUP')) {
        return '订单';
    }
    if (type.includes('AFTER')) {
        return '售后';
    }
    return '系统';
}

async function loadMessages() {
    loading.value = true;
    try {
        const page = await pageMessages({ pageNum: 1, pageSize: 50, userId: state.user.id }, { silent: true });
        messages.value = page?.list || [];
    } catch (error) {
        messages.value = [];
        console.info('消息接口加载失败，页面展示空态', error);
    } finally {
        loading.value = false;
    }
}

async function openMessage(item: UserMessageDTO) {
    await markRead(item, false);
    const category = displayCategory(item);
    if (category === '订单' && item.bizNo) {
        navigateUser(`/pages/order/detail?id=${item.bizNo}`);
        return;
    }
    if (category === '售后' && item.bizNo) {
        navigateUser(`/pages/aftersale/detail?id=${item.bizNo}`);
        return;
    }
    showUserToast('消息已标记为已读');
}

async function markRead(item: UserMessageDTO, toast = true) {
    if (item.readStatus === 1) {
        if (toast) {
            showUserToast('消息已读');
        }
        return;
    }
    try {
        await markMessageReadApi(item.id, { userId: state.user.id });
        item.readStatus = 1;
        if (toast) {
            showUserToast('消息已标记为已读');
        }
    } catch {
        if (toast) {
            showUserToast('标记已读失败', 'warn');
        }
    }
}

async function readAll() {
    try {
        await markAllMessagesReadApi({ userId: state.user.id });
        messages.value.forEach((item) => {
            if (activeCategory.value === '全部' || displayCategory(item) === activeCategory.value) {
                item.readStatus = 1;
            }
        });
        showUserToast('消息已全部标记为已读');
    } catch {
        showUserToast('全部已读失败', 'warn');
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
    void loadMessages();
});
</script>
