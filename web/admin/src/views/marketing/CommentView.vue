<template>
  <section>
    <h1 class="page-title">评论中心</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="用户/商品" clearable style="width: 180px" />
        <el-select v-model="score" placeholder="评分" clearable style="width: 110px">
          <el-option v-for="s in [5,4,3,2,1]" :key="s" :label="`${s} 星`" :value="s" />
        </el-select>
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in commentStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" @click="query">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>评论列表</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="用户" width="120"><template #default="{ row }">{{ userNames.get(row.userId) || '-' }}</template></el-table-column>
        <el-table-column label="商品" width="160"><template #default="{ row }">{{ productNames.get(row.productId) || '-' }}</template></el-table-column>
        <el-table-column label="评分" width="120"><template #default="{ row }"><span class="stars" :class="{ low: row.score <= 2 }">{{ '★'.repeat(row.score) }}{{ '☆'.repeat(5 - row.score) }}</span></template></el-table-column>
        <el-table-column prop="content" label="评论内容" min-width="220" />
        <el-table-column prop="createTime" label="时间" width="180" />
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="statusMeta(row.status).text" :type="statusMeta(row.status).type" /></template></el-table-column>
      </el-table>
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="total, prev, pager, next" @current-change="load" />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref } from 'vue';
import { BFilterBar, BTag } from '@/components/common';
import { pageOperationProducts } from '@/api/dashboard';
import { pageAdminUsers, pageUserComments, type UserCommentDTO } from '@/api/management';

const kw = ref(''); const score = ref<number | ''>(''); const status = ref<number | ''>('');
const sourceRows = ref<UserCommentDTO[]>([]);
const userNames = ref(new Map<number, string>());
const productNames = ref(new Map<number, string>());
const total = ref(0); const loading = ref(false); const pageNum = ref(1); const pageSize = 20;
const commentStatusMap = { 1: { text: '展示中', type: 'ok' }, 2: { text: '已隐藏', type: 'pri' }, 3: { text: '已删除', type: 'danger' } } as const;
function statusMeta(value: number) { return commentStatusMap[value as keyof typeof commentStatusMap] || { text: String(value), type: 'pri' as const }; }
const rows = computed(() => sourceRows.value.filter((row) => {
    const keyword = kw.value.trim();
    return (score.value === '' || row.score === score.value)
        && (status.value === '' || row.status === status.value)
        && (!keyword || userNames.value.get(row.userId)?.includes(keyword) || productNames.value.get(row.productId)?.includes(keyword));
}));
async function load() {
    loading.value = true;
    try {
        const [comments, users, products] = await Promise.all([
            pageUserComments({ pageNum: pageNum.value, pageSize }),
            pageAdminUsers({ pageNum: 1, pageSize: 200 }),
            pageOperationProducts({ pageNum: 1, pageSize: 200 })
        ]);
        sourceRows.value = comments.list;
        total.value = comments.total;
        userNames.value = new Map(users.list.map((item) => [item.id, item.nickname || item.userNo]));
        productNames.value = new Map(products.list.map((item) => [item.id, item.productName]));
    } catch {
        sourceRows.value = [];
        total.value = 0;
        ElMessage.error('评论列表加载失败');
    } finally { loading.value = false; }
}
function query() { pageNum.value = 1; load(); }
function reset() { kw.value = ''; score.value = ''; status.value = ''; query(); }
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.stars { color: var(--b1-warn); font-size: 13px; }
.stars.low { color: var(--b1-danger); }
</style>
