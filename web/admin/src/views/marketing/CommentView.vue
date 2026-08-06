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
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>评论列表</b><span class="cnt">共 {{ rows.length }} 条</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="user" label="用户" width="100" />
        <el-table-column prop="product" label="商品" width="130" />
        <el-table-column label="评分" width="120"><template #default="{ row }"><span class="stars" :class="{ low: row.score <= 2 }">{{ '★'.repeat(row.score) }}{{ '☆'.repeat(5 - row.score) }}</span></template></el-table-column>
        <el-table-column prop="content" label="评论内容" min-width="220" />
        <el-table-column prop="time" label="时间" width="130" />
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="commentStatusMap[row.status].text" :type="commentStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'pending'" class="lnk lnk--danger" @click="toException(row)">转异常</span>
            <span v-if="row.status !== 'deleted'" class="lnk" @click="toggleHide(row)">{{ row.status === 'hidden' ? '显示' : '隐藏' }}</span>
            <span v-if="row.status !== 'deleted'" class="lnk lnk--danger" @click="del(row)">删除</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import { BFilterBar, BTag } from '@/components/common';
import { comments, commentStatusMap, type CommentRow } from '@/mock/user';

const router = useRouter();
const kw = ref(''); const score = ref<number | ''>(''); const status = ref('');
const rows = computed(() => comments.filter((c) =>
    (!kw.value || c.user.includes(kw.value) || c.product.includes(kw.value)) &&
    (score.value === '' || c.score === score.value) &&
    (!status.value || c.status === status.value)));

function reset() { kw.value = ''; score.value = ''; status.value = ''; }
function toggleHide(row: CommentRow) { ElMessage.success(`已${row.status === 'hidden' ? '显示' : '隐藏'}评论（示例）`); }
function del(row: CommentRow) {
    ElMessageBox.prompt('删除后不可恢复，请填写删除原因（将保留内容摘要留痕）', '删除确认', {
        type: 'warning', confirmButtonText: '确认删除', inputPlaceholder: '删除原因'
    }).then(({ value }) => ElMessage.success(`已删除评论 ${row.commentNo}，原因：${value || '未填写'}（示例）`)).catch(() => {});
}
function toException(row: CommentRow) {
    ElMessage.success(`已将低评分评论 ${row.commentNo} 转异常中心`);
    setTimeout(() => router.push('/operation/exception'), 500);
}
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
