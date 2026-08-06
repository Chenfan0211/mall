<template>
  <div>
    <div class="bar">
      <span class="hint"><BIcon name="Info" :size="14" /> 展示类目为树形，用于前台导航</span>
      <el-button type="primary" size="small" @click="msg('新增', '一级类目')"><BIcon name="Plus" :size="14" /> 新增一级类目</el-button>
    </div>
    <el-table v-loading="loading" :data="rows" row-key="id" default-expand-all :tree-props="{ children: 'children' }" style="width: 100%">
      <el-table-column prop="categoryName" label="类目名称" min-width="220" />
      <el-table-column prop="categoryCode" label="编码" width="180" />
      <el-table-column prop="sortNo" label="排序" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }"><BTag :text="row.status === 1 ? '启用' : '停用'" :type="row.status === 1 ? 'ok' : 'pri'" /></template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <span class="lnk" @click="msg('编辑', row.categoryName)">编辑</span>
          <span v-if="row.parentId === 0" class="lnk" @click="msg('新增子类目于', row.categoryName)">加子级</span>
          <span class="lnk lnk--danger" @click="msg(row.status === 1 ? '停用' : '启用', row.categoryName)">{{ row.status === 1 ? '停用' : '启用' }}</span>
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
        rows.value = (await pageCategories({ categoryType: 1 })) as CategoryDTO[];
    } catch {
        ElMessage.error('展示类目加载失败');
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
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
