<template>
  <section>
    <h1 class="page-title">上架作业</h1>
    <div class="panel">
      <div class="phead"><b>上架任务</b><span class="cnt">共 {{ putawayRows.length }} 项；上架需绑定目标库区库位，完成后更新库存</span></div>
      <el-table :data="putawayRows" style="width: 100%">
        <el-table-column prop="putawayNo" label="上架单号" width="160" />
        <el-table-column prop="inboundNo" label="来源入库单" width="160" />
        <el-table-column prop="skuName" label="商品" min-width="150" />
        <el-table-column label="数量" width="90"><template #default="{ row }"><span class="mono">{{ row.qty }}</span></template></el-table-column>
        <el-table-column prop="fromZone" label="来源库区" width="110" />
        <el-table-column label="目标库位" width="180">
          <template #default="{ row }">
            <span v-if="row.targetLocation">{{ row.targetZone }} / {{ row.targetLocation }}</span>
            <span v-else class="unbound">待分配</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120"><template #default="{ row }"><BTag :text="putawayStatusMap[row.status].text" :type="putawayStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'wait_bind'" class="lnk" @click="openBind(row)">分配库位</span>
            <span v-if="row.status === 'doing'" class="lnk" @click="done(row)">完成上架</span>
            <span class="lnk" @click="msg('明细 ' + row.putawayNo)">明细</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 分配库位弹窗 -->
    <el-dialog v-model="bindVisible" title="分配上架库位" width="440px">
      <el-form v-if="cur" label-width="88px">
        <el-form-item label="商品"><span>{{ cur.skuName }}（{{ cur.qty }}）</span></el-form-item>
        <el-form-item label="目标库区">
          <el-select v-model="bindZone" placeholder="选择库区" style="width: 100%" @change="bindLoc = ''">
            <el-option v-for="z in zoneOptions" :key="z" :label="z" :value="z" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标库位">
          <el-select v-model="bindLoc" placeholder="选择库位" style="width: 100%" :disabled="!bindZone">
            <el-option v-for="l in (locationOptions[bindZone] || [])" :key="l" :label="l" :value="l" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bindVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!bindZone || !bindLoc" @click="confirmBind">确认分配</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BTag } from '@/components/common';
import { putawayRows, putawayStatusMap, zoneOptions, locationOptions, type PutawayRow } from '@/mock/wms';

const bindVisible = ref(false);
const cur = ref<PutawayRow | null>(null);
const bindZone = ref(''); const bindLoc = ref('');

function openBind(row: PutawayRow) { cur.value = row; bindZone.value = ''; bindLoc.value = ''; bindVisible.value = true; }
function confirmBind() {
    ElMessage.success(`已分配至 ${bindZone.value} / ${bindLoc.value}（示例）`);
    bindVisible.value = false;
}
function done(row: PutawayRow) {
    ElMessageBox.confirm(`确认「${row.putawayNo}」上架完成？将写入库存并生成入库流水。`, '完成上架', { type: 'warning' })
        .then(() => ElMessage.success('已完成上架（示例）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.unbound { color: var(--b1-warn); font-weight: 600; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
