<template>
  <section>
    <h1 class="page-title">自提点管理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="kw" placeholder="门店名称/团长" clearable style="width: 200px" />
        <el-input v-model="city" placeholder="城市" clearable style="width: 130px" />
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in stationStatusMap" :key="k" :label="v.text" :value="k" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>自提点列表</b><span class="cnt">共 {{ rows.length }} 个</span></div>
      <el-table :data="rows" style="width: 100%">
        <el-table-column prop="name" label="门店名称" min-width="140" />
        <el-table-column prop="leader" label="团长" width="90" />
        <el-table-column prop="city" label="城市" width="80" />
        <el-table-column label="会员数" width="90"><template #default="{ row }"><span class="mono">{{ row.members }}</span></template></el-table-column>
        <el-table-column label="履约率" width="170">
          <template #default="{ row }"><BProgress :pct="row.fulfillRate" :color="row.fulfillRate >= 96 ? 'ok' : row.fulfillRate >= 90 ? 'warn' : 'danger'" /></template>
        </el-table-column>
        <el-table-column label="评分" width="80"><template #default="{ row }"><span class="score" :class="{ low: row.score < 4 }">{{ row.score }}</span></template></el-table-column>
        <el-table-column label="佣金" width="110"><template #default="{ row }"><span class="mono">¥{{ row.commission }}</span></template></el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="stationStatusMap[row.status].text" :type="stationStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <span class="lnk" @click="openDetail(row)">详情</span>
            <span v-if="row.status !== 'off'" class="lnk lnk--danger" @click="toggle(row, '停用')">停用</span>
            <span v-else class="lnk" @click="toggle(row, '启用')">启用</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-drawer v-model="drawerVisible" :title="current?.name" size="520px">
      <div v-if="current" class="sd">
        <dl class="kv">
          <div><dt>门店编号</dt><dd>{{ current.stationNo }}</dd></div>
          <div><dt>团长</dt><dd>{{ current.leader }}</dd></div>
          <div><dt>城市</dt><dd>{{ current.city }}</dd></div>
          <div><dt>地址</dt><dd>{{ current.address }}</dd></div>
          <div><dt>会员数</dt><dd>{{ current.members }}</dd></div>
          <div><dt>状态</dt><dd><BTag :text="stationStatusMap[current.status].text" :type="stationStatusMap[current.status].type" /></dd></div>
        </dl>
        <h4><BIcon name="ShieldAlert" :size="16" /> 风控信息</h4>
        <div class="risk">
          <div class="risk__i"><span class="risk__k">月度履约率</span><span class="risk__v">{{ current.fulfillRate }}%</span></div>
          <div class="risk__i"><span class="risk__k">综合评分</span><span class="risk__v" :class="{ low: current.score < 4 }">{{ current.score }}</span></div>
          <div class="risk__i"><span class="risk__k">低评分评论</span><span class="risk__v" :class="{ warn: current.lowScoreCount > 3 }">{{ current.lowScoreCount }} 条</span></div>
          <div class="risk__i"><span class="risk__k">异常事件</span><span class="risk__v" :class="{ warn: current.exceptionCount > 0 }">{{ current.exceptionCount }} 起</span></div>
        </div>
      </div>
    </el-drawer>
  </section>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BProgress, BIcon } from '@/components/common';
import { stations, stationStatusMap, type StationRow } from '@/mock/station';

const kw = ref(''); const city = ref(''); const status = ref('');
const drawerVisible = ref(false); const current = ref<StationRow>();

const rows = computed(() => stations.filter((s) =>
    (!kw.value || s.name.includes(kw.value) || s.leader.includes(kw.value)) &&
    (!city.value || s.city.includes(city.value)) &&
    (!status.value || s.status === status.value)));

function reset() { kw.value = city.value = status.value = ''; }
function openDetail(row: StationRow) { current.value = row; drawerVisible.value = true; }
function toggle(row: StationRow, label: string) {
    ElMessageBox.confirm(`确认${label}「${row.name}」？`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.success(`已${label}（示例）`)).catch(() => {});
}
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.score { font-weight: 600; color: var(--b1-ok); }
.score.low { color: var(--b1-danger); }
.kv { margin: 0 0 20px; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); } dt { width: 90px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
h4 { display: flex; align-items: center; gap: 7px; margin: 0 0 12px; font-size: 13.5px; font-weight: 650; }
.risk { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.risk__i { padding: 14px 16px; background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 10px; }
.risk__k { display: block; font-size: 12px; color: var(--b1-muted); }
.risk__v { display: block; margin-top: 6px; font-size: 18px; font-weight: 700; }
.risk__v.low, .risk__v.warn { color: var(--b1-danger); }
</style>
