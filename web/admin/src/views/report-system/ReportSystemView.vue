<template>
  <section>
    <div class="head">
      <h1 class="page-title">报表中心</h1>
      <span class="sub">第一版仅提供固定报表与导出，暂不含自定义 BI / 大屏</span>
    </div>
    <el-alert type="warning" :closable="false" show-icon style="margin-bottom: 16px"
      title="示例数据：报表服务（mall-report）尚未部署，固定报表 / 导出接口未就绪，页面为演示态，服务上线后接入。" />

    <div class="layout">
      <!-- 左：报表目录 -->
      <div class="panel cat">
        <div class="phead"><b>固定报表目录</b><span class="cnt">{{ reportDefs.length }} 张</span></div>
        <ul class="rlist">
          <li v-for="r in reportDefs" :key="r.code" :class="{ on: cur.code === r.code }" @click="cur = r">
            <BIcon name="FileBarChart" :size="16" />
            <div class="rmeta"><b>{{ r.name }}</b><span>{{ r.group }} · {{ r.updateFreq }}</span></div>
          </li>
        </ul>
      </div>

      <!-- 右：维度筛选 + 预览 -->
      <div class="panel main">
        <div class="phead"><b>{{ cur.name }}</b><span class="cnt">{{ cur.desc }}</span></div>
        <BFilterBar>
          <el-date-picker v-model="range" type="daterange" range-separator="~" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
          <el-select v-for="d in cur.dims" :key="d" :placeholder="'全部' + d" clearable style="width: 130px">
            <el-option label="示例项" value="1" />
          </el-select>
          <template #actions>
            <el-button type="primary" @click="query"><BIcon name="Search" :size="15" /> 查询</el-button>
            <el-button @click="exportReport"><BIcon name="Download" :size="15" /> 导出</el-button>
          </template>
        </BFilterBar>

        <el-table :data="reportSample" style="width: 100%">
          <el-table-column prop="date" label="日期" width="120" />
          <el-table-column prop="city" label="城市" width="90" />
          <el-table-column label="GMV(元)" min-width="120"><template #default="{ row }"><span class="mono">{{ row.gmv.toLocaleString() }}</span></template></el-table-column>
          <el-table-column label="订单量" width="100"><template #default="{ row }"><span class="mono">{{ row.orders.toLocaleString() }}</span></template></el-table-column>
          <el-table-column label="客单价" width="100"><template #default="{ row }"><span class="mono">{{ row.avgPrice }}</span></template></el-table-column>
          <el-table-column label="履约率" width="110"><template #default="{ row }"><span class="mono">{{ row.fulfillRate }}%</span></template></el-table-column>
        </el-table>
        <div class="note"><BIcon name="Info" :size="14" /> 数据每日更新（{{ cur.updateFreq }}），导出将生成异步任务，可在下方导出记录查看进度。</div>
      </div>
    </div>

    <!-- 导出任务记录 -->
    <div class="panel">
      <div class="phead"><b>导出记录</b><span class="cnt">共 {{ exportTasks.length }} 条</span></div>
      <el-table :data="exportTasks" style="width: 100%">
        <el-table-column prop="taskNo" label="任务编号" width="170" />
        <el-table-column prop="reportName" label="报表" min-width="150" />
        <el-table-column prop="range" label="数据范围" min-width="180" />
        <el-table-column prop="applicant" label="申请人" width="100" />
        <el-table-column prop="createTime" label="申请时间" width="130" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="exportStatusMap[row.status].text" :type="exportStatusMap[row.status].type" /></template></el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <span v-if="row.status === 'done'" class="lnk" @click="msg('下载 ' + row.taskNo)">下载</span>
            <span v-else-if="row.status === 'failed'" class="lnk" @click="msg('重试 ' + row.taskNo)">重试</span>
            <span v-else class="muted">生成中…</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { reportDefs, reportSample, exportTasks, exportStatusMap, type ReportDef } from '@/mock/report';

const cur = ref<ReportDef>(reportDefs[0]);
const range = ref('');

function query() { ElMessage.success(`查询「${cur.value.name}」（示例）`); }
function exportReport() { ElMessage.success(`已提交导出任务：${cur.value.name}（示例，见导出记录）`); }
function msg(label: string) { ElMessage.success(`${label}（示例）`); }
</script>

<style scoped lang="scss">
.head { display: flex; align-items: baseline; gap: 12px; margin-bottom: 16px; }
.head .sub { font-size: 12px; color: var(--b1-muted); }
.layout { display: grid; grid-template-columns: 300px 1fr; gap: 16px; margin-bottom: 16px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); margin-bottom: 16px; }
.layout .panel { margin-bottom: 0; }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.cat .rlist { list-style: none; margin: 0; padding: 0 8px 12px; }
.cat li { display: flex; align-items: center; gap: 10px; padding: 11px 12px; border-radius: 10px; cursor: pointer; color: var(--b1-muted); }
.cat li:hover { background: var(--b1-panel2); }
.cat li.on { background: color-mix(in srgb, var(--b1-pri) 12%, transparent); color: var(--b1-pri); }
.cat li.on .rmeta b { color: var(--b1-pri); }
.rmeta { display: flex; flex-direction: column; b { font-size: 13.5px; font-weight: 600; color: var(--b1-text); } span { font-size: 11.5px; color: var(--b1-muted); } }
.note { display: flex; align-items: center; gap: 6px; padding: 12px 20px; font-size: 12.5px; color: var(--b1-muted); border-top: 1px solid var(--b1-bd); }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
.muted { font-size: 13px; color: var(--b1-muted); }
</style>
