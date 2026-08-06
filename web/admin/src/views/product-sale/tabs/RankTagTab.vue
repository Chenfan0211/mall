<template>
  <div>
    <el-alert type="warning" :closable="false" class="mockbar" show-icon
      title="榜单标签接口未就绪（后端 /product/rank-tags 暂返回异常），当前为示例数据" />
    <div class="bar">
      <el-select v-model="tagFilter" placeholder="全部榜单" clearable size="default" style="width: 160px">
        <el-option label="热销榜" value="HOT" /><el-option label="新品榜" value="NEW" />
      </el-select>
      <el-button type="primary" size="small" @click="check"><BIcon name="ShieldCheck" :size="14" /> 发布前校验</el-button>
    </div>

    <el-alert v-if="checked" :type="invalidCount ? 'error' : 'success'" :closable="false" class="chk">
      <template #title>
        <span v-if="invalidCount">校验未通过：{{ invalidCount }} 项存在冲突，需处理后才能发布</span>
        <span v-else>校验通过：全部榜单项可正常发布</span>
      </template>
    </el-alert>

    <el-table :data="rows" style="width: 100%">
      <el-table-column prop="tagName" label="榜单" width="120" />
      <el-table-column prop="productName" label="商品" min-width="180" />
      <el-table-column prop="city" label="城市" width="90" />
      <el-table-column label="排名" width="90">
        <template #default="{ row }"><span class="rank">{{ row.rank }}</span></template>
      </el-table-column>
      <el-table-column label="校验" min-width="240">
        <template #default="{ row }">
          <span v-if="row.valid" class="ok"><BIcon name="CircleCheck" :size="14" /> 可上榜</span>
          <span v-else class="bad"><BIcon name="CircleAlert" :size="14" /> {{ row.conflict }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <span class="lnk" @click="msg('调整排名', row.productName)">调排名</span>
          <span class="lnk lnk--danger" @click="msg('移出榜单', row.productName)">移出</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BIcon } from '@/components/common';
import { rankTags } from '@/mock/product';

const tagFilter = ref(''); const checked = ref(false);
const rows = computed(() => rankTags.filter((r) => !tagFilter.value || r.tagCode === tagFilter.value));
const invalidCount = computed(() => rows.value.filter((r) => !r.valid).length);

function check() { checked.value = true; ElMessage.info('已执行发布前校验（排名冲突/可售/团期/城市）'); }
function msg(action: string, name: string) { ElMessage.success(`${action}「${name}」（示例）`); }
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
