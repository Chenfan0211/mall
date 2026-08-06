<template>
  <section>
    <h1 class="page-title">待办中心</h1>
    <div class="panel">
      <BFilterBar>
        <el-select v-model="filter.priority" placeholder="全部优先级" clearable style="width: 140px">
          <el-option label="P0" :value="1" /><el-option label="P1" :value="2" /><el-option label="P2" :value="3" />
        </el-select>
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="待处理" :value="10" /><el-option label="处理中" :value="20" /><el-option label="已超时" :value="60" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="load">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>待办列表</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="todoNo" label="待办号" width="200" />
        <el-table-column label="类型" width="100"><template #default="{ row }">{{ bizLabel(row.sourceBizType) }}</template></el-table-column>
        <el-table-column prop="title" label="事项" min-width="220" />
        <el-table-column label="处理角色" width="110"><template #default="{ row }">{{ roleName(row.processRoleCode) }}</template></el-table-column>
        <el-table-column label="优先级" width="90">
          <template #default="{ row }"><span class="pri" :class="`pri--${priLabel(row.priority)}`">{{ priLabel(row.priority) }}</span></template>
        </el-table-column>
        <el-table-column label="截止" width="140"><template #default="{ row }">{{ fmt(row.dueTime) }}</template></el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><BTag :text="statusText[row.status] || row.status" :type="statusType(row.status)" /></template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <span v-perm="'operation:todo:approve'" class="lnk" @click="act(row, '通过')">通过</span>
            <span v-perm="'operation:todo:reject'" class="lnk" @click="act(row, '驳回')">驳回</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          layout="prev, pager, next, total"
          :total="total"
          :page-size="query.pageSize"
          :current-page="query.pageNum"
          @current-change="onPage"
        />
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BTag } from '@/components/common';
import { pageOperationTodos, type TodoDTO, type OperationTodoQuery } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<TodoDTO[]>([]);
const total = ref(0);
const filter = reactive<{ priority?: number; status?: number }>({ priority: undefined, status: undefined });
const query = reactive<OperationTodoQuery>({ pageNum: 1, pageSize: 10 });

const roleNameMap: Record<string, string> = {
    platform_admin: '平台管理员', city_operator: '城市运营', buyer: '采购员',
    aftersale: '售后专员', finance: '财务', warehouse: '仓配', risk: '风控', driver: '司机', station_leader: '团长'
};
const bizMap: Record<string, string> = { order: '订单', purchase: '采购', aftersale: '售后', withdraw: '提现', product: '商品', station: '团长', sale: '团期' };
// 状态 10待处理 20处理中 30已处理 40已驳回 50已取消 60已超时 70已关闭
const statusText: Record<number, string> = { 10: '待处理', 20: '处理中', 30: '已处理', 40: '已驳回', 50: '已取消', 60: '已超时', 70: '已关闭' };
function roleName(code?: string) { return code ? roleNameMap[code] ?? code : '—'; }
function bizLabel(code?: string) { return code ? bizMap[code] ?? code : '—'; }
// 优先级 1基：1→P0 2→P1 3→P2
function priLabel(p?: number) { return p === 1 ? 'P0' : p === 3 ? 'P2' : 'P1'; }
function statusType(s: number): 'pri' | 'ok' | 'warn' | 'danger' {
    if (s === 10) return 'warn';
    if (s === 20) return 'pri';
    if (s === 40 || s === 60) return 'danger';
    return 'ok';
}
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : ''; }

async function load() {
    loading.value = true;
    try {
        const res = await pageOperationTodos({ ...query, priority: filter.priority, status: filter.status });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('待办列表加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.priority = filter.status = undefined; query.pageNum = 1; load(); }
function act(row: TodoDTO, label: string) { ElMessage.info(`${label}：${row.title}（待接审批接口）`); }

onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.pri { padding: 2px 8px; font-size: 11px; font-weight: 700; border-radius: 6px; }
.pri--P0 { color: var(--b1-danger); background: var(--b1-danger-soft); }
.pri--P1 { color: var(--b1-warn); background: var(--b1-warn-soft); }
.pri--P2 { color: var(--b1-pri); background: var(--b1-pri-soft); }
.lnk { margin-right: 14px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
