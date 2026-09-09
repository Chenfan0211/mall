<template>
  <section>
    <div class="head">
      <h1 class="page-title">消息触达</h1>
    </div>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="通知标题" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in messageStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="query">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>发送记录</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="msgNo" label="消息编号" width="170" />
        <el-table-column prop="title" label="标题" min-width="180" />
        <el-table-column label="渠道" width="120"><template #default="{ row }">{{ channelName(row.channelType) }}</template></el-table-column>
        <el-table-column label="接收方" width="150"><template #default="{ row }">{{ row.receiverType }} / {{ row.receiverId || '-' }}</template></el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="触达数" width="90"><template #default>-</template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMeta(row.sendStatus).text" :type="statusMeta(row.sendStatus).type" /></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageMessages, type MessageRecordDTO } from '@/api/management';

const kw = ref(''); const status = ref<number | ''>('');
const rows = ref<MessageRecordDTO[]>([]); const total = ref(0); const loading = ref(false);
const pageNum = ref(1); const pageSize = 20;
const messageStatusMap = { 10: { text: '待发送', type: 'pri' }, 20: { text: '成功', type: 'ok' }, 30: { text: '失败', type: 'danger' } } as const;
function statusMeta(value: number) { return messageStatusMap[value as keyof typeof messageStatusMap] || { text: String(value), type: 'pri' as const }; }
function channelName(value: number) { return ({ 1: '站内信', 2: '公众号模板', 3: '短信' } as Record<number, string>)[value] || String(value); }
async function load() {
    loading.value = true;
    try {
        const result = await pageMessages({ pageNum: pageNum.value, pageSize, keyword: kw.value, sendStatus: status.value });
        rows.value = result.list;
        total.value = result.total;
    } catch {
        rows.value = [];
        total.value = 0;
        ElMessage.error('消息记录加载失败');
    } finally { loading.value = false; }
}
function query() { pageNum.value = 1; load(); }
function reset() { kw.value = ''; status.value = ''; query(); }
onMounted(load);
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
