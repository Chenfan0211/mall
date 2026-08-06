<template>
  <section>
    <div class="head">
      <h1 class="page-title">消息触达</h1>
      <el-button type="primary" @click="create"><BIcon name="Plus" :size="16" /> 新建通知</el-button>
    </div>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="通知标题" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in messageStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>发送记录</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="msgNo" label="消息编号" width="170" />
        <el-table-column prop="title" label="标题" min-width="180" />
        <el-table-column prop="channel" label="渠道" width="120" />
        <el-table-column prop="target" label="目标人群" width="130" />
        <el-table-column prop="sendTime" label="发送时间" width="130" />
        <el-table-column label="触达数" width="90"><template #default="{ row }"><span class="mono">{{ row.reach }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="messageStatusMap[row.status].text" :type="messageStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'draft'" class="lnk" @click="send(row)">发送</span>
            <span class="lnk" @click="msg('查看', row)">查看</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { messages, messageStatusMap, type MessageRow } from '@/mock/user';

const kw = ref(''); const status = ref('');
const rows = computed(() => messages.filter((m) =>
    (!kw.value || m.title.includes(kw.value)) && (!status.value || m.status === status.value)));

function reset() { kw.value = status.value = ''; }
function create() { ElMessage.success('新建通知（示例）'); }
function send(row: MessageRow) {
    ElMessageBox.confirm(`确认发送「${row.title}」给「${row.target}」？`, '发送确认', { type: 'warning' })
        .then(() => ElMessage.success('已发送（示例）')).catch(() => {});
}
function msg(label: string, row: MessageRow) { ElMessage.info(`${label}：${row.msgNo}（示例）`); }
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
