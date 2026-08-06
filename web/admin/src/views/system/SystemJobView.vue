<template>
  <section>
    <h1 class="page-title">系统任务</h1>
    <div class="panel">
      <div class="phead">
        <b><BIcon name="Timer" :size="18" /> 定时任务调度</b>
        <span class="cnt">基于 XXL-Job，此处监控与手动触发，Cron 变更需走运维</span>
      </div>
      <el-table :data="jobs" style="width: 100%">
        <el-table-column prop="jobName" label="任务名称" width="160" />
        <el-table-column prop="cron" label="Cron 表达式" width="160"><template #default="{ row }"><span class="code">{{ row.cron }}</span></template></el-table-column>
        <el-table-column prop="handler" label="执行器" min-width="180"><template #default="{ row }"><span class="code">{{ row.handler }}</span></template></el-table-column>
        <el-table-column prop="lastRun" label="上次执行" width="130" />
        <el-table-column label="上次结果" width="100"><template #default="{ row }"><BTag :text="jobResultMap[row.lastResult].text" :type="jobResultMap[row.lastResult].type" /></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="jobStatusMap[row.status].text" :type="jobStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="trigger(row)">手动触发</span>
            <span v-if="row.status === 'running'" class="lnk lnk--danger" @click="toggle(row, '暂停')">暂停</span>
            <span v-else class="lnk" @click="toggle(row, '恢复')">恢复</span>
            <span class="lnk" @click="msg('日志 ' + row.jobName)">日志</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus';
import { BTag, BIcon } from '@/components/common';
import { jobs, jobStatusMap, jobResultMap, type JobRow } from '@/mock/system';

function trigger(row: JobRow) {
    ElMessageBox.confirm(`确认立即手动触发「${row.jobName}」一次？`, '手动触发', { type: 'warning' })
        .then(() => ElMessage.success('已触发（示例）')).catch(() => {});
}
function toggle(row: JobRow, label: string) {
    ElMessageBox.confirm(`确认${label}任务「${row.jobName}」？`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.success(`已${label}（示例）`)).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.code { font-size: 12px; color: var(--b1-muted); font-family: var(--b1-mono, monospace); }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
