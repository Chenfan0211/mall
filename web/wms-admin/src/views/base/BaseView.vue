<template>
  <section>
    <h1 class="page-title">基础数据</h1>
    <div class="panel">
      <div class="phead"><b>仓储基础档案</b><span class="cnt">仓库 / 库区 / 线路 / 司机；档案变更走运维，此处只读查看</span></div>
      <el-tabs v-model="tab" class="tabs">
        <el-tab-pane label="仓库" name="wh">
          <el-table :data="warehouses" style="width: 100%">
            <el-table-column prop="code" label="仓库编码" width="140" />
            <el-table-column prop="name" label="仓库名称" min-width="150" />
            <el-table-column prop="city" label="城市" width="100" />
            <el-table-column prop="type" label="类型" width="110" />
            <el-table-column prop="manager" label="负责人" width="140" />
            <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="row.status" :type="row.status === '启用' ? 'ok' : 'danger'" /></template></el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="库区" name="zone">
          <el-table :data="zones" style="width: 100%">
            <el-table-column prop="code" label="库区编码" width="140" />
            <el-table-column prop="name" label="库区名称" min-width="150" />
            <el-table-column prop="type" label="温层" width="120" />
            <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="row.status" :type="row.status === '启用' ? 'ok' : 'danger'" /></template></el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="配送线路" name="line">
          <el-table :data="lines" style="width: 100%">
            <el-table-column prop="code" label="线路编码" width="140" />
            <el-table-column prop="name" label="线路名称" min-width="150" />
            <el-table-column prop="driver" label="默认司机" width="140" />
            <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="row.status" :type="row.status === '启用' ? 'ok' : 'danger'" /></template></el-table-column>
          </el-table>
        </el-tab-pane>
        <el-tab-pane label="司机档案" name="driver">
          <el-table :data="drivers" style="width: 100%">
            <el-table-column prop="driverNo" label="司机编号" width="140" />
            <el-table-column prop="name" label="姓名" width="120" />
            <el-table-column prop="mobile" label="手机号" width="150" />
            <el-table-column prop="vehicleNo" label="车牌" width="140" />
            <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="row.status" :type="row.status === '在岗' ? 'ok' : 'warn'" /></template></el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { BTag } from '@/components/common';
import { warehouses, zones, lines, drivers } from '@/data/wms';

const tab = ref('wh');
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px 4px; b { font-size: 15px; font-weight: 650; } .cnt { font-size: 12px; color: var(--b1-muted); } }
.tabs { padding: 0 20px 12px; }
</style>
