<template>
  <div>
    <div class="bar">
      <el-select v-model="tagFilter" placeholder="全部榜单" clearable size="default" style="width: 160px">
        <el-option v-for="item in sourceRows" :key="item.id" :label="item.tagName" :value="item.tagCode" />
      </el-select>
    </div>

    <el-table v-loading="loading" :data="rows" style="width: 100%">
      <el-table-column prop="tagName" label="榜单" width="120" />
      <el-table-column prop="tagCode" label="标签编码" min-width="180" />
      <el-table-column prop="categoryId" label="类目ID" width="110"><template #default="{ row }">{{ row.categoryId || '-' }}</template></el-table-column>
      <el-table-column prop="sortNo" label="排序" width="90" />
      <el-table-column label="状态" min-width="120"><template #default="{ row }">{{ row.status === 1 ? '启用' : '停用' }}</template></el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref } from 'vue';
import { BIcon } from '@/components/common';
import { pageRankTags, type RankTagDTO } from '@/api/management';

const tagFilter = ref(''); const sourceRows = ref<RankTagDTO[]>([]); const loading = ref(false);
const rows = computed(() => sourceRows.value.filter((row) => !tagFilter.value || row.tagCode === tagFilter.value));
async function load() {
    loading.value = true;
    try { sourceRows.value = (await pageRankTags({ pageNum: 1, pageSize: 200 })).list; }
    catch { sourceRows.value = []; ElMessage.error('榜单标签加载失败'); }
    finally { loading.value = false; }
}
onMounted(load);
</script>

<style scoped lang="scss">
.mockbar { margin-bottom: 14px; }
.bar { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.bar .el-button { margin-left: auto; }
.chk { margin-bottom: 14px; }
.rank { display: inline-grid; place-items: center; width: 24px; height: 24px; font-size: 12px; font-weight: 700; color: #fff; background: var(--b1-brand-grad); border-radius: 7px; }
.ok { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: var(--b1-ok); }
.bad { display: inline-flex; align-items: center; gap: 5px; font-size: 13px; color: var(--b1-danger); }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
