<template>
  <section>
    <h1 class="page-title">权限与账号</h1>
    <div class="panel">
      <el-tabs v-model="tab" class="b1-tabs">
        <!-- 后台账号 -->
        <el-tab-pane label="后台账号" name="account">
          <div class="bar">
            <el-input v-model="kw" placeholder="用户名 / 姓名" clearable style="width: 220px" />
            <el-button type="primary" class="add" @click="msg('新增账号')"><BIcon name="Plus" :size="15" /> 新增账号</el-button>
          </div>
          <el-table :data="accountRows" style="width: 100%">
            <el-table-column prop="username" label="用户名" width="120" />
            <el-table-column prop="realName" label="姓名" width="110" />
            <el-table-column prop="role" label="角色" width="120" />
            <el-table-column prop="dataScope" label="数据范围" width="110" />
            <el-table-column prop="phone" label="手机号" width="130" />
            <el-table-column prop="lastLogin" label="最近登录" width="130" />
            <el-table-column label="状态" width="90"><template #default="{ row }"><BTag :text="accountStatusMap[row.status].text" :type="accountStatusMap[row.status].type" /></template></el-table-column>
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <span class="lnk" @click="msg('编辑 ' + row.username)">编辑</span>
                <span class="lnk" @click="resetPwd(row)">重置密码</span>
                <span v-if="row.status === 'enabled'" class="lnk lnk--danger" @click="toggleAcc(row, '停用')">停用</span>
                <span v-else class="lnk" @click="toggleAcc(row, '启用')">启用</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 角色 -->
        <el-tab-pane label="角色" name="role">
          <div class="bar">
            <span class="tip">数据范围按角色隔离（平台/城市运营/供应商/采购员/自提点团长/仓库/司机）</span>
            <el-button type="primary" class="add" @click="msg('新增角色')"><BIcon name="Plus" :size="15" /> 新增角色</el-button>
          </div>
          <el-table :data="roles" style="width: 100%">
            <el-table-column prop="roleCode" label="角色编码" width="160" />
            <el-table-column prop="roleName" label="角色名称" width="130" />
            <el-table-column prop="dataScope" label="数据范围" width="110" />
            <el-table-column label="成员数" width="90"><template #default="{ row }"><span class="mono">{{ row.memberCount }}</span></template></el-table-column>
            <el-table-column prop="remark" label="说明" min-width="220" />
            <el-table-column label="操作" width="200" fixed="right">
              <template #default="{ row }">
                <span class="lnk" @click="msg('配置权限 ' + row.roleName)">配置权限</span>
                <span class="lnk" @click="msg('编辑 ' + row.roleName)">编辑</span>
                <span v-if="!row.builtin" class="lnk lnk--danger" @click="delRole(row)">删除</span>
                <span v-else class="muted">内置</span>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 权限菜单 -->
        <el-tab-pane label="权限菜单" name="perm">
          <div class="bar"><span class="tip">三层权限：菜单权限 → 按钮权限 → 数据权限。此处维护菜单与按钮项。</span></div>
          <el-tree :data="permTree" :props="{ label: 'label', children: 'children' }" default-expand-all node-key="id" class="ptree">
            <template #default="{ data }">
              <span class="tnode">
                <BIcon :name="data.type === 'menu' ? 'Menu' : 'MousePointerClick'" :size="14" />
                <span class="tlabel">{{ data.label }}</span>
                <span class="tcode">{{ data.code }}</span>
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
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BTag, BIcon } from '@/components/common';
import { accounts, accountStatusMap, roles, permTree, type AccountRow, type RoleRow } from '@/mock/system';

const tab = ref('account');
const kw = ref('');
const accountRows = computed(() => accounts.filter((a) => !kw.value || a.username.includes(kw.value) || a.realName.includes(kw.value)));

function msg(label: string) { ElMessage.success(`${label}（示例）`); }
function resetPwd(row: AccountRow) {
    ElMessageBox.confirm(`确认重置「${row.realName}」的登录密码？重置后将生成随机初始密码。`, '重置密码', { type: 'warning' })
        .then(() => ElMessage.success('已重置（示例）')).catch(() => {});
}
function toggleAcc(row: AccountRow, label: string) {
    ElMessageBox.confirm(`确认${label}账号「${row.username}」？`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.success(`已${label}（示例）`)).catch(() => {});
}
function delRole(row: RoleRow) {
    ElMessageBox.confirm(`确认删除角色「${row.roleName}」？请先确保该角色下无成员。`, '删除角色', { type: 'warning' })
        .then(() => ElMessage.success('已删除（示例）')).catch(() => {});
}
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
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.muted { font-size: 13px; color: var(--b1-muted); }
</style>
