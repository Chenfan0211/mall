<template>
  <view class="service-page shop-page" data-m-page="receivers">
    <view class="service-head">
      <view class="order-nav">
        <button class="uni-inline-bold order-back" @click="goMine">‹</button>
        <b class="uni-inline-bold">提货人信息</b>
        <span class="uni-inline-text">{{ receivers.length }}条</span>
      </view>
    </view>

    <view class="service-list">
      <view class="receiver-add-card">
        <view>
          <b class="uni-inline-bold">新增提货人</b>
          <span class="uni-inline-text">填写姓名和手机号。</span>
        </view>
        <button class="uni-inline-bold service-action" @click="formVisible = !formVisible">{{ formVisible ? '收起' : '新增' }}</button>
      </view>

      <view v-if="formVisible" class="service-form-card service-card">
        <h3 class="uni-heading-3">{{ editingId ? '编辑提货人' : '新增提货人' }}</h3>
        <input v-model="name" placeholder="提货人姓名" />
        <input v-model="mobile" placeholder="手机号" />
        <button class="uni-inline-bold primary" @click="saveReceiver">{{ editingId ? '保存修改' : '保存提货人' }}</button>
      </view>

      <view
        v-for="item in sortedReceivers"
        :key="item.id"
        class="receiver-row"
        :class="{ default: item.defaultFlag === 1 }"
      >
        <view>
          <b class="uni-inline-bold">{{ item.pickupName }} {{ item.pickupMobile }}</b>
          <span class="uni-inline-text">手机号 {{ item.pickupMobile }}<br />{{ item.defaultFlag === 1 ? '结算页默认使用' : '备用提货人' }}</span>
          <view class="receiver-tags">
            <em class="uni-inline-emphasis" v-if="item.defaultFlag === 1">默认</em>
          </view>
        </view>
        <view class="receiver-actions">
          <button class="uni-inline-bold service-action" :class="{ used: item.defaultFlag === 1 }" @click="makeDefault(item.id)">
            {{ item.defaultFlag === 1 ? '默认' : '设默认' }}
          </button>
          <button class="uni-inline-bold service-action" @click="editReceiver(item)">编辑</button>
          <button class="uni-inline-bold service-action danger" @click="askRemove(item.id)">删除</button>
        </view>
      </view>

      <EmptyActionCard
        v-if="!loading && receivers.length === 0"
        title="暂无提货人信息"
        sub="下单前可手动新增提货人。"
        icon="人"
        button-text="返回我的"
        @action="goMine"
      />
    </view>

    <ConfirmDialog
      :visible="removeDialog.visible"
      title="删除提货人"
      content="确认删除该提货人？默认提货人删除后会自动选择下一条。"
      confirm-text="删除"
      danger
      @cancel="removeDialog.visible = false"
      @confirm="removeCurrent"
    />
    <UserToast />
    <UserTabBar active="mine" />
  </view>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';

import ConfirmDialog from '@/components/ConfirmDialog.vue';
import EmptyActionCard from '@/components/EmptyActionCard.vue';
import UserTabBar from '@/components/UserTabBar.vue';
import UserToast from '@/components/UserToast.vue';
import {
    createReceiver,
    deleteReceiverApi,
    pageReceivers,
    setDefaultReceiverApi,
    updateReceiverApi,
    type UserPickupPersonDTO
} from '@/api/user';
import { navigateUser, showUserToast, useUserState } from '@/stores/userState';

const state = useUserState();
const receivers = ref<UserPickupPersonDTO[]>([]);
const loading = ref(false);
const name = ref('');
const mobile = ref('');
const formVisible = ref(false);
const editingId = ref(0);
const removeDialog = reactive({
    visible: false,
    id: 0
});
const sortedReceivers = computed(() => [...receivers.value].sort((left, right) => Number(right.defaultFlag) - Number(left.defaultFlag)));

async function loadData() {
    loading.value = true;
    try {
        const page = await pageReceivers({ pageNum: 1, pageSize: 50, status: 1 }, { silent: true });
        receivers.value = page?.list || [];
        state.receivers = receivers.value.map((item) => ({
            id: item.id,
            name: item.pickupName,
            mobile: item.pickupMobile,
            defaultFlag: item.defaultFlag === 1
        }));
    } catch (error) {
        receivers.value = [];
        console.info('提货人接口加载失败，已展示空提货人', error);
    } finally {
        loading.value = false;
    }
}

async function saveReceiver() {
    if (!name.value.trim() || !/^1\d{10}$/.test(mobile.value.trim())) {
        showUserToast('请填写正确的提货人姓名和手机号', 'warn');
        return;
    }
    const payload = {
        pickupName: name.value.trim(),
        pickupMobile: mobile.value.trim(),
        defaultFlag: receivers.value.length === 0 ? 1 : 0
    };
    try {
        const editing = Boolean(editingId.value);
        if (editingId.value) {
            await updateReceiverApi(editingId.value, payload);
        } else {
            await createReceiver(payload);
        }
        name.value = '';
        mobile.value = '';
        editingId.value = 0;
        formVisible.value = false;
        showUserToast(editing ? '提货人已更新' : '提货人已保存');
        await loadData();
    } catch (error) {
        console.info('保存提货人失败', error);
        showUserToast('保存失败，请稍后重试', 'warn');
    }
}

async function makeDefault(id: number) {
    try {
        await setDefaultReceiverApi(id, {});
        showUserToast('默认提货人已更新');
        await loadData();
    } catch (error) {
        console.info('设置默认提货人失败', error);
        showUserToast('设置失败，请稍后重试', 'warn');
    }
}

function editReceiver(receiver: UserPickupPersonDTO) {
    editingId.value = receiver.id;
    name.value = receiver.pickupName;
    mobile.value = receiver.pickupMobile;
    formVisible.value = true;
}

function askRemove(id: number) {
    removeDialog.id = id;
    removeDialog.visible = true;
}

async function removeCurrent() {
    try {
        await deleteReceiverApi(removeDialog.id, {});
        showUserToast('提货人已删除');
        await loadData();
    } catch (error) {
        console.info('删除提货人失败', error);
        showUserToast('删除失败，请稍后重试', 'warn');
    } finally {
        removeDialog.visible = false;
    }
}

function goMine() {
    navigateUser('/pages/mine/index', true);
}

onMounted(() => {
    void loadData();
});
</script>
