<template>
  <section>
    <div class="head">
      <h1 class="page-title">活动运营</h1>
      <el-button type="primary" @click="msg('新增运营位')"><BIcon name="Plus" :size="16" /> 新增运营位</el-button>
    </div>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="活动名称" clearable style="width: 200px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in activityStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>运营位</b><span class="cnt">共 {{ rows.length }} 个</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="name" label="活动名称" min-width="150" />
        <el-table-column prop="position" label="展示位置" width="120" />
        <el-table-column prop="type" label="类型" width="100" />
        <el-table-column prop="validRange" label="有效期" width="150" />
        <el-table-column label="商品数" width="90"><template #default="{ row }"><span class="mono">{{ row.productCount }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="activityStatusMap[row.status].text" :type="activityStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="msg('编辑')">编辑</span>
            <span class="lnk" @click="msg('查看商品')">商品</span>
            <span v-if="row.status !== 'online'" class="lnk" @click="toggle(row, '发布')">发布</span>
            <span v-else class="lnk lnk--danger" @click="toggle(row, '停用')">停用</span>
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
import { activities, activityStatusMap, type ActivityRow } from '@/mock/user';

const kw = ref(''); const status = ref('');
const rows = computed(() => activities.filter((a) =>
    (!kw.value || a.name.includes(kw.value)) && (!status.value || a.status === status.value)));

function reset() { kw.value = status.value = ''; }
function toggle(row: ActivityRow, label: string) {
    ElMessageBox.confirm(`确认${label}「${row.name}」？${label === '发布' ? '发布前将校验商品可售性。' : ''}`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.success(`已${label}（示例）`)).catch(() => {});
}
function msg(label: string) { ElMessage.success(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; margin-bottom: 16px; }
.head .el-button { margin-left: auto; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
</style>
