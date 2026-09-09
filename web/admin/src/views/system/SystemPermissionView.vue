<template>
  <section>
    <h1 class="page-title">权限与账号</h1>
    <div class="panel">
      <el-tabs v-model="tab" class="b1-tabs">
        <el-tab-pane label="后台账号" name="account">
          <div class="bar">
            <el-input v-model="accountFilter.keyword" placeholder="用户名 / 手机号" clearable style="width: 220px" @keyup.enter="accountQuery.pageNum = 1; loadAccounts()" />
          </div>
          <el-table v-loading="accountLoading" :data="accounts" style="width: 100%">
            <el-table-column prop="username" label="用户名" width="130" />
            <el-table-column label="姓名" width="110"><template #default>-</template></el-table-column>
            <el-table-column label="角色" width="120"><template #default>-</template></el-table-column>
            <el-table-column label="数据范围" width="110"><template #default>-</template></el-table-column>
            <el-table-column label="手机号" width="130"><template #default="{ row }">{{ row.mobile || '-' }}</template></el-table-column>
            <el-table-column label="最近登录" width="160"><template #default="{ row }">{{ fmt(row.lastLoginTime) }}</template></el-table-column>
            <el-table-column label="状态" width="90"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
          </el-table>
          <div class="pager"><el-pagination layout="prev, pager, next, total" :total="accountTotal" :page-size="accountQuery.pageSize" :current-page="accountQuery.pageNum" @current-change="onAccountPage" /></div>
        </el-tab-pane>

        <el-tab-pane label="角色" name="role">
          <div class="bar"><span class="tip">数据范围按角色隔离</span></div>
          <el-table v-loading="roleLoading" :data="roles" style="width: 100%">
            <el-table-column prop="roleCode" label="角色编码" width="170" />
            <el-table-column prop="roleName" label="角色名称" width="140" />
            <el-table-column prop="portalCode" label="所属门户" width="120" />
            <el-table-column label="成员数" width="90"><template #default>-</template></el-table-column>
            <el-table-column label="说明" min-width="220"><template #default="{ row }">{{ row.remark || '-' }}</template></el-table-column>
            <el-table-column label="状态" width="90"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
          </el-table>
          <div class="pager"><el-pagination layout="prev, pager, next, total" :total="roleTotal" :page-size="roleQuery.pageSize" :current-page="roleQuery.pageNum" @current-change="onRolePage" /></div>
        </el-tab-pane>

        <el-tab-pane label="权限菜单" name="perm">
          <div class="bar"><span class="tip">菜单与按钮权限项</span></div>
          <el-tree v-loading="menuLoading" :data="menuTree" :props="{ label: 'label', children: 'children' }" default-expand-all node-key="id" class="ptree">
            <template #default="{ data }">
              <span class="tnode">
                <BIcon :name="data.type === 'menu' ? 'Menu' : 'MousePointerClick'" :size="14" />
                <span class="tlabel">{{ data.label }}</span><span class="tcode">{{ data.code }}</span>
                <BTag :text="data.type === 'menu' ? '菜单' : '按钮'" :type="data.type === 'menu' ? 'pri' : 'warn'" />
              </span>
            </template>
          </el-tree>
        </el-tab-pane>
      </el-tabs>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { BTag, BIcon } from '@/components/common';
import { listSystemMenus, pageSystemAccounts, pageSystemRoles, type SystemAccountDTO, type SystemMenuDTO, type SystemRoleDTO } from '@/api/dashboard';

type MenuNode = { id: number; label: string; code: string; type: 'menu' | 'button'; children: MenuNode[] };
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'danger' }> = { 0: { text: '停用', type: 'danger' }, 1: { text: '启用', type: 'ok' } };
const tab = ref('account');
const accountLoading = ref(false); const roleLoading = ref(false); const menuLoading = ref(false);
const accounts = ref<SystemAccountDTO[]>([]); const roles = ref<SystemRoleDTO[]>([]); const menus = ref<SystemMenuDTO[]>([]);
const accountTotal = ref(0); const roleTotal = ref(0);
const accountFilter = reactive<{ keyword?: string }>({});
const accountQuery = reactive({ pageNum: 1, pageSize: 10 });
const roleQuery = reactive({ pageNum: 1, pageSize: 10 });
function fmt(value?: string) { return value ? value.replace('T', ' ').slice(0, 16) : '-'; }
function buildTree(items: SystemMenuDTO[], parentId?: number): MenuNode[] {
    return items.filter((item) => (item.parentId || undefined) === parentId).sort((a, b) => a.sortNo - b.sortNo).map((item) => ({
        id: item.id, label: item.menuName, code: item.menuCode, type: item.menuType === 3 ? 'button' : 'menu', children: buildTree(items, item.id)
    }));
}
const menuTree = computed(() => buildTree(menus.value));
async function loadAccounts() {
    accountLoading.value = true;
    try {
        const result = await pageSystemAccounts({ ...accountQuery, keyword: accountFilter.keyword });
        accounts.value = result.list; accountTotal.value = result.total;
    } catch { accounts.value = []; accountTotal.value = 0; } finally { accountLoading.value = false; }
}
async function loadRoles() {
    roleLoading.value = true;
    try {
        const result = await pageSystemRoles(roleQuery);
        roles.value = result.list; roleTotal.value = result.total;
    } catch { roles.value = []; roleTotal.value = 0; } finally { roleLoading.value = false; }
}
async function loadMenus() {
    menuLoading.value = true;
    try { menus.value = await listSystemMenus(); } catch { menus.value = []; } finally { menuLoading.value = false; }
}
function onAccountPage(page: number) { accountQuery.pageNum = page; loadAccounts(); }
function onRolePage(page: number) { roleQuery.pageNum = page; loadRoles(); }
onMounted(() => { loadAccounts(); loadRoles(); loadMenus(); });
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.b1-tabs { padding: 8px 20px 16px; }
.bar { display: flex; align-items: center; gap: 12px; margin: 4px 0 14px; }
.bar .add { margin-left: auto; }
.bar .tip { font-size: 12.5px; color: var(--b1-muted); }
.ptree { padding: 6px 4px 12px; }
.tnode { display: flex; align-items: center; gap: 10px; }
.tlabel { font-size: 13.5px; font-weight: 550; }
.tcode { font-size: 12px; color: var(--b1-muted); font-family: var(--b1-mono, monospace); }
.pager { display: flex; justify-content: flex-end; padding: 14px 0 0; }
</style>
