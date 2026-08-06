<template>
  <div class="app">
    <aside class="side">
      <div class="logo">
        <i><BIcon name="Boxes" :size="20" /></i>
        <b>社区团购<span>运营台</span><small>Operation Console</small></b>
      </div>
      <div class="side-search">
        <BIcon name="Search" :size="15" />
        <input v-model="keyword" placeholder="搜索菜单…" @keydown.esc="keyword = ''" />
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
                <span v-if="item.badge" class="cnt">{{ item.badge }}</span>
              </div>
            </div>
          </div>
        </template>
      </nav>
      <div class="foot">
        <i>{{ userInitial }}</i>
        <span>{{ username }}<small>{{ roleName }}</small></span>
      </div>
    </aside>
    <div class="body">
      <header class="topbar">
        <div class="search">
          <BIcon name="Search" :size="16" />
          <input placeholder="搜索订单、团期、供应商…" />
          <kbd>⌘K</kbd>
        </div>
        <div class="tb-r">
          <div class="tb-ic"><BIcon name="Bell" :size="18" /><span class="dot" /></div>
          <div class="tb-ic"><BIcon name="Settings" :size="18" /></div>
          <div class="ava" @click="logout">
            <i>{{ userInitial }}</i><span>{{ username }}</span>
            <BIcon name="ChevronDown" :size="14" />
          </div>
        </div>
      </header>
      <div class="tabbar">
        <div
          v-for="(tab, i) in tabsStore.tabs"
          :key="tab.path"
          class="tab"
          :class="{ on: isActive(tab.path) }"
          @click="go(tab.path)"
          @contextmenu.prevent="openCtx($event, tab.path)"
        >
          <span>{{ tab.title }}</span>
          <BIcon
            v-if="i !== 0"
            name="X"
            :size="13"
            class="tab__close"
            @click.stop="closeTab(tab.path)"
          />
        </div>
      </div>
      <main class="main">
        <div class="crumb">
          <BIcon name="House" :size="14" />
          <span>{{ currentGroup }}</span>
          <BIcon name="ChevronRight" :size="13" class="crumb__sep" />
          <b>{{ route.meta.title || '运营后台' }}</b>
        </div>
        <router-view v-slot="{ Component }">
          <keep-alive :max="20">
            <component :is="Component" :key="route.path" />
          </keep-alive>
        </router-view>
      </main>
    </div>

    <!-- 标签右键菜单 -->
    <div v-if="ctx.show" class="ctx-mask" @click="ctx.show = false" @contextmenu.prevent="ctx.show = false">
      <div class="ctx" :style="{ left: ctx.x + 'px', top: ctx.y + 'px' }" @click.stop>
        <div class="ctx__i" :class="{ disabled: ctx.path === HOME_TAB.path }" @click="ctxCloseSelf">
          <BIcon name="X" :size="15" /> 关闭当前
        </div>
        <div class="ctx__i" @click="ctxCloseOthers"><BIcon name="ArrowLeftRight" :size="15" /> 关闭其他</div>
        <div class="ctx__i" @click="ctxCloseAll"><BIcon name="ListX" :size="15" /> 关闭全部</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useSessionStore } from '@/store/session';
import { useTabsStore, HOME_TAB } from '@/store/tabs';
import { menuGroups } from './menu';
import { roles } from '@/mock/system';
import BIcon from '@/components/common/BIcon.vue';

const route = useRoute();
const router = useRouter();
const sessionStore = useSessionStore();
const tabsStore = useTabsStore();

// 每次进入页面登记为标签
watch(
    () => route.path,
    () => {
        if (route.meta.title) {
            tabsStore.addTab({ path: route.path, title: String(route.meta.title) });
        }
    },
    { immediate: true }
);

function closeTab(path: string) {
    const target = tabsStore.removeTab(path);
    if (isActive(path) && target !== route.path) router.push(target);
}

// 标签右键菜单
const ctx = reactive({ show: false, x: 0, y: 0, path: '' });
function openCtx(e: MouseEvent, path: string) {
    ctx.show = true;
    ctx.x = e.clientX;
    ctx.y = e.clientY;
    ctx.path = path;
}
function ctxCloseSelf() {
    if (ctx.path === HOME_TAB.path) return;
    closeTab(ctx.path);
    ctx.show = false;
}
function ctxCloseOthers() {
    tabsStore.closeOthers(ctx.path);
    if (!isActive(ctx.path)) router.push(ctx.path);
    ctx.show = false;
}
function ctxCloseAll() {
    tabsStore.closeAll();
    if (route.path !== HOME_TAB.path) router.push(HOME_TAB.path);
    ctx.show = false;
}

const username = computed(() => sessionStore.username || '运营');
const userInitial = computed(() => username.value.charAt(0));
const roleName = computed(
    () => roles.find((r) => r.roleCode === sessionStore.roleCode)?.roleName ?? '平台管理员'
);

// 按当前角色权限动态过滤菜单：仅保留有权访问的二级项，丢弃空分组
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
    return visibleGroups.value[0]?.group ?? '运营中心';
});

// 手风琴：默认只展开当前路由所在的一级菜单，其余折叠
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
@use './admin-layout.scss';
</style>
