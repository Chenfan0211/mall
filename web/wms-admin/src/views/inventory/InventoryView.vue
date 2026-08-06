<template>
  <section>
    <h1 class="page-title">库存管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="商品 / 批次 / 库位" clearable style="width: 220px" />
        <el-select v-model="zone" placeholder="全部库区" clearable style="width: 150px">
          <el-option v-for="z in zoneList" :key="z" :label="z" :value="z" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary"><BIcon name="Search" :size="15" /> 查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>实时库存</b><span class="cnt">可用 = 在库 − 锁定 − 冻结；库存变动一律走流水，不允许负库存</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="skuName" label="商品" min-width="150" />
        <el-table-column prop="batchNo" label="批次" width="130" />
        <el-table-column prop="zone" label="库区" width="120" />
        <el-table-column prop="location" label="库位" width="110" />
        <el-table-column label="在库" width="90"><template #default="{ row }"><span class="mono">{{ row.inStock }}</span></template></el-table-column>
        <el-table-column label="锁定" width="90"><template #default="{ row }"><span class="mono">{{ row.locked }}</span></template></el-table-column>
        <el-table-column label="可用" width="90"><template #default="{ row }"><span class="mono ok">{{ row.available }}</span></template></el-table-column>
        <el-table-column label="冻结" width="90"><template #default="{ row }"><span class="mono" :class="{ danger: row.frozen > 0 }">{{ row.frozen }}</span></template></el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <span v-perm="'wms:inventory:freeze'" class="lnk" @click="adjust(row)">冻结/解冻</span>
            <span class="lnk" @click="msg('流水 ' + row.skuName)">流水</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BIcon } from '@/components/common';
import { inventoryRows, type InventoryRow } from '@/mock/wms';

const kw = ref(''); const zone = ref('');
const zoneList = [...new Set(inventoryRows.map((r) => r.zone))];
const rows = computed(() => inventoryRows.filter((r) =>
    (!kw.value || r.skuName.includes(kw.value) || r.batchNo.includes(kw.value) || r.location.includes(kw.value)) &&
    (!zone.value || r.zone === zone.value)));

function reset() { kw.value = zone.value = ''; }
function adjust(row: InventoryRow) {
    ElMessageBox.confirm(`对「${row.skuName}」批次 ${row.batchNo} 做冻结/解冻调整？调整将生成库存流水并记操作日志。`, '库存调整', { type: 'warning' })
        .then(() => ElMessage.success('已提交调整（示例，留痕）')).catch(() => {});
}
function msg(label: string) { ElMessage.info(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.ok { color: var(--b1-ok); font-weight: 650; }
.danger { color: var(--b1-danger); font-weight: 650; }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
