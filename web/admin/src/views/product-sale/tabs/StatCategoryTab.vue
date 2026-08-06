<template>
  <div>
    <div class="bar">
      <span class="hint"><BIcon name="Info" :size="14" /> 统计类目用于报表与经营分析归类</span>
      <el-button type="primary" size="small" @click="msg('新增', '统计类目')"><BIcon name="Plus" :size="14" /> 新增统计类目</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" style="width: 100%">
      <el-table-column prop="categoryName" label="类目名称" min-width="200" />
      <el-table-column prop="categoryCode" label="编码" width="180" />
      <el-table-column prop="sortNo" label="排序" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }"><BTag :text="row.status === 1 ? '启用' : '停用'" :type="row.status === 1 ? 'ok' : 'pri'" /></template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <span class="lnk" @click="msg('编辑', row.categoryName)">编辑</span>
          <span class="lnk" @click="msg('查看绑定商品', row.categoryName)">绑定商品</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BIcon, BTag } from '@/components/common';
import { pageCategories, type CategoryDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<CategoryDTO[]>([]);

async function load() {
    loading.value = true;
    try {
        rows.value = (await pageCategories({ categoryType: 2 })) as CategoryDTO[];
    } catch {
        ElMessage.error('统计类目加载失败');
    } finally {
        loading.value = false;
    }
}
function msg(action: string, name: string) { ElMessage.info(`${action}「${name}」（待接类目维护接口）`); }

onMounted(load);
</script>

<style scoped lang="scss">
.bar { display: flex; align-items: center; margin-bottom: 14px; }
.hint { display: flex; align-items: center; gap: 6px; font-size: 12.5px; color: var(--b1-muted); }
.bar .el-button { margin-left: auto; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
