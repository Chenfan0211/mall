<template>
  <div>
    <div class="bar">
      <span class="hint"><BIcon name="Info" :size="14" /> 展示类目为树形，用于前台导航</span>
    </div>
    <el-table v-loading="loading" :data="rows" row-key="id" default-expand-all :tree-props="{ children: 'children' }" style="width: 100%">
      <el-table-column prop="categoryName" label="类目名称" min-width="220" />
      <el-table-column prop="categoryCode" label="编码" width="180" />
      <el-table-column prop="sortNo" label="排序" width="90" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }"><BTag :text="row.status === 1 ? '启用' : '停用'" :type="row.status === 1 ? 'ok' : 'pri'" /></template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { onMounted, ref } from 'vue';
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
