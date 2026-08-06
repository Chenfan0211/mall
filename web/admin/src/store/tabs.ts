import { defineStore } from 'pinia';

export interface TabItem {
    path: string;
    title: string;
}

// 首页标签，固定不可关闭
export const HOME_TAB: TabItem = { path: '/dashboard', title: '运营驾驶舱' };

export const useTabsStore = defineStore('tabs', {
    state: () => ({
        tabs: [{ ...HOME_TAB }] as TabItem[]
    }),
    actions: {
        addTab(tab: TabItem) {
            if (!tab.path || tab.path === HOME_TAB.path) return;
            if (!this.tabs.some((t) => t.path === tab.path)) {
                this.tabs.push({ path: tab.path, title: tab.title });
            }
        },
        // 关闭标签，返回关闭后应跳转的路径
        removeTab(path: string): string {
            const idx = this.tabs.findIndex((t) => t.path === path);
            if (idx <= 0) return path; // 首页不可关闭
            this.tabs.splice(idx, 1);
            return this.tabs[idx - 1]?.path ?? HOME_TAB.path;
        },
        closeOthers(path: string) {
            this.tabs = this.tabs.filter((t) => t.path === HOME_TAB.path || t.path === path);
        },
        closeAll() {
            this.tabs = [{ ...HOME_TAB }];
        }
    }
});
