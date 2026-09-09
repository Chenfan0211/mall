<template>
  <div class="app">
    <aside class="side">
      <div class="logo">
        <i><BIcon name="Warehouse" :size="20" /></i>
        <b>WMS 仓储<span>履约台</span><small>Warehouse Console</small></b>
      </div>
      <div class="side-search">
        <BIcon name="Search" :size="15" />
        <input v-model="keyword" placeholder="搜索作业菜单…" @keydown.esc="keyword = ''" />
        <BIcon v-if="keyword" name="X" :size="14" class="side-search__clear" @click="keyword = ''" />
      </div>

      <nav class="nav-scroll">
        <!-- 搜索结果：直接列出匹配的二级菜单 -->
        <template v-if="keyword">
          <div
            v-for="r in searchResults"
            :key="r.path"
            class="nav"
            :class="{ on: isActive(r.path) }"
            role="button"
            tabindex="0"
            @click="go(r.path)"
            @keydown.enter="go(r.path)"
            @keydown.space.prevent="go(r.path)"
          >
            <BIcon :name="r.icon" :size="17" />
            <span>{{ r.title }}</span>
            <span class="nav__grp">{{ r.group }}</span>
          </div>
          <div v-if="!searchResults.length" class="nav-empty">无匹配菜单</div>
        </template>

        <!-- 默认：手风琴一级菜单，二级折叠 -->
        <template v-else>
          <div v-for="grp in visibleGroups" :key="grp.group" class="grp-block">
            <div
              class="grp"
              :class="{ open: openGroup === grp.group }"
              role="button"
              tabindex="0"
              :aria-expanded="openGroup === grp.group"
              @click="toggleGroup(grp.group)"
              @keydown.enter="toggleGroup(grp.group)"
              @keydown.space.prevent="toggleGroup(grp.group)"
            >
              <BIcon :name="grp.icon" :size="19" />
              <span>{{ grp.group }}</span>
              <BIcon name="ChevronDown" :size="16" class="grp__arrow" />
            </div>
            <div v-show="openGroup === grp.group" class="sub">
              <div
                v-for="item in grp.items"
                :key="item.path"
                class="nav"
                :class="{ on: isActive(item.path) }"
                role="button"
                tabindex="0"
                @click="go(item.path)"
                @keydown.enter="go(item.path)"
                @keydown.space.prevent="go(item.path)"
              >
                <span class="nav__dot" />
                <span>{{ item.title }}</span>
                <span v-if="item.code" class="code">{{ item.code }}</span>
              </div>
            </div>
          </div>
        </template>
      </nav>
      <div class="foot">
        <i>{{ userInitial }}</i>
        <span>{{ username }}<small>广州中心仓 · {{ roleName }}</small></span>
      </div>
    </aside>
    <div class="body">
      <header class="topbar">
        <div class="search">
          <BIcon name="Search" :size="16" />
          <input placeholder="搜索单号、SKU、库位…" />
          <kbd>⌘K</kbd>
        </div>
        <div class="tb-r">
          <el-tag type="success" effect="plain" round>仅授权库区数据</el-tag>
          <div class="tb-ic"><BIcon name="Bell" :size="18" /><span class="dot" /></div>
          <div class="ava" @click="logout">
            <i>{{ userInitial }}</i><span>{{ username }}</span>
            <BIcon name="ChevronDown" :size="14" />
          </div>
        </div>
      </header>
      <main v-loading="wmsDataLoading" class="main" element-loading-text="正在加载仓储数据">
        <div class="crumb">
          <BIcon name="House" :size="14" />
          <span>{{ currentGroup }}</span>
          <BIcon name="ChevronRight" :size="13" class="crumb__sep" />
          <b>{{ route.meta.title || '仓库后台' }}</b>
        </div>
        <el-alert v-if="wmsDataError" :title="wmsDataError" type="error" show-icon :closable="false" />
        <router-view v-slot="{ Component }">
          <keep-alive :max="20">
            <component :is="Component" :key="route.path" />
          </keep-alive>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useSessionStore } from '@/store/session';
import { loadWmsData, wmsDataError, wmsDataLoading } from '@/data/wms';
import { menuGroups } from './menu';
import BIcon from '@/components/common/BIcon.vue';

const route = useRoute();
const router = useRouter();
const sessionStore = useSessionStore();
const roleNameMap: Record<string, string> = {
    wms_supervisor: '仓库主管', wms_receiver: '收货员', wms_loader: '装车员',
    wms_picker: '拣货员', wms_driver: '司机'
};

const username = computed(() => sessionStore.username || '仓库主管');
const userInitial = computed(() => username.value.charAt(0));
const roleName = computed(() => roleNameMap[sessionStore.roleCode] ?? '仓库主管');

onMounted(async () => {
    try {
        await loadWmsData();
    } catch {
        ElMessage.error('仓储数据加载失败，请稍后重试');
    }
});

// 按当前岗位角色动态过滤菜单：仅保留有权访问的二级项，丢弃空分组
const visibleGroups = computed(() =>
    menuGroups
        .map((grp) => ({ ...grp, items: grp.items.filter((i) => sessionStore.hasPerm(i.permission)) }))
        .filter((grp) => grp.items.length > 0)
);

function isActive(path: string): boolean {
    return route.path === path || route.path.startsWith(path + '/');
}

const currentGroup = computed(() => {
    for (const grp of visibleGroups.value) {
        if (grp.items.some((i) => isActive(i.path))) return grp.group;
    }
    return visibleGroups.value[0]?.group ?? '工作台';
});

// 手风琴：默认只展开当前路由所在的一级菜单
const openGroup = ref(currentGroup.value);
function toggleGroup(name: string) {
    openGroup.value = openGroup.value === name ? '' : name;
}
watch(currentGroup, (g) => {
    if (!keyword.value) openGroup.value = g;
});

// 侧边栏搜索：跨分组匹配二级菜单，直达
const keyword = ref('');
const searchResults = computed(() => {
    const kw = keyword.value.trim().toLowerCase();
    if (!kw) return [];
    const out: Array<{ title: string; path: string; icon: string; group: string }> = [];
    for (const grp of visibleGroups.value) {
        for (const item of grp.items) {
            if (item.title.toLowerCase().includes(kw) || grp.group.toLowerCase().includes(kw)) {
                out.push({ title: item.title, path: item.path, icon: item.icon, group: grp.group });
            }
        }
    }
    return out;
});

function go(path: string) {
    if (route.path !== path) router.push(path);
    keyword.value = '';
}

function logout() {
    sessionStore.clearSession();
    router.push('/login');
}
</script>

<style scoped lang="scss">
@use './wms-layout.scss';
</style>
