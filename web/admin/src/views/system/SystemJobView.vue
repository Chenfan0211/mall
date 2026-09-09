<template>
  <section>
    <h1 class="page-title">系统任务</h1>
    <div class="panel">
      <div class="phead">
        <b><BIcon name="Timer" :size="18" /> 定时任务调度</b>
        <span class="cnt">基于 XXL-Job，此处监控与手动触发，Cron 变更需走运维</span>
      </div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="taskName" label="任务名称" width="180" />
        <el-table-column prop="taskCode" label="任务编码" min-width="180"><template #default="{ row }"><span class="code">{{ row.taskCode }}</span></template></el-table-column>
        <el-table-column prop="bizNo" label="业务编号" min-width="160"><template #default="{ row }">{{ row.bizNo || '-' }}</template></el-table-column>
        <el-table-column prop="retryCount" label="重试次数" width="90" />
        <el-table-column prop="nextRetryTime" label="下次重试" width="170"><template #default="{ row }">{{ row.nextRetryTime || '-' }}</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMeta(row.status).text" :type="statusMeta(row.status).type" /></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BTag, BIcon } from '@/components/common';
import { pageJobTasks, type JobTaskDTO } from '@/api/management';

const rows = ref<JobTaskDTO[]>([]);
const loading = ref(false);
const pageNum = ref(1);
const pageSize = 20;
const total = ref(0);
const statusMap = {
    10: { text: '待执行', type: 'pri' }, 20: { text: '执行中', type: 'warn' },
    30: { text: '成功', type: 'ok' }, 40: { text: '失败', type: 'danger' }, 50: { text: '关闭', type: 'pri' }
} as const;
function statusMeta(status: number) {
    return statusMap[status as keyof typeof statusMap] || { text: String(status), type: 'pri' as const };
}
async function load() {
    loading.value = true;
    try {
        const result = await pageJobTasks({ pageNum: pageNum.value, pageSize });
        rows.value = result.list;
        total.value = result.total;
    } catch {
        rows.value = [];
        total.value = 0;
        ElMessage.error('系统任务加载失败');
    } finally {
        loading.value = false;
    }
}
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.code { font-size: 12px; color: var(--b1-muted); font-family: var(--b1-mono, monospace); }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
