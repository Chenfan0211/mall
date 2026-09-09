<template>
  <section>
    <h1 class="page-title">基础配置</h1>
    <div class="panel">
      <el-tabs v-model="tab" class="b1-tabs">
        <!-- 基础配置 -->
        <el-tab-pane label="基础配置" name="config">
          <div class="bar">
            <el-input v-model="kw" placeholder="配置名称 / 键" clearable style="width: 240px" />
            <span class="tip">改动交易/团期/财务类配置会影响线上业务，请谨慎并留痕。</span>
          </div>
          <el-table v-loading="loading" :data="configs" style="width: 100%">
            <el-table-column label="范围" width="90"><template #default="{ row }"><BTag :text="scopeName(row.configScopeType)" type="pri" /></template></el-table-column>
            <el-table-column prop="configName" label="配置名称" min-width="200" />
            <el-table-column prop="configCode" label="配置键" width="220"><template #default="{ row }"><span class="code">{{ row.configCode }}</span></template></el-table-column>
            <el-table-column prop="configValue" label="当前值" width="180"><template #default="{ row }"><span class="mono">{{ row.configValue }}</span></template></el-table-column>
            <el-table-column prop="versionNo" label="版本" width="80" />
          </el-table>
        </el-tab-pane>

        <!-- 数据字典 -->
        <el-tab-pane label="数据字典" name="dict">
          <div class="dict">
            <div class="dcol">
              <div class="dhead">字典类型</div>
              <ul class="dlist">
                <li v-for="t in dictTypes" :key="t.typeCode" :class="{ on: curType === t.typeCode }" @click="curType = t.typeCode">
                  <div class="dmeta"><b>{{ t.typeName }}</b><span>{{ t.typeCode }}</span></div>
                  <span class="dcnt">{{ t.itemCount }}</span>
                </li>
              </ul>
            </div>
            <div class="dmain">
              <div class="bar">
                <b class="dtitle">{{ curTypeName }} · 字典项</b>
              </div>
              <el-table :data="curItems" style="width: 100%">
                <el-table-column prop="itemValue" label="值" width="120"><template #default="{ row }"><span class="mono">{{ row.itemValue }}</span></template></el-table-column>
                <el-table-column prop="itemLabel" label="标签" min-width="160" />
                <el-table-column prop="sort" label="排序" width="90" />
                <el-table-column label="启用" width="90"><template #default="{ row }"><BTag :text="row.enabled ? '启用' : '停用'" :type="row.enabled ? 'ok' : 'danger'" /></template></el-table-column>
              </el-table>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref } from 'vue';
import { BTag, BIcon } from '@/components/common';
import { listSystemDictItems, type SystemDictItemDTO } from '@/api/dashboard';
import { pageSystemConfigs, type SystemConfigDTO } from '@/api/management';

const tab = ref('config');
const kw = ref('');
const loading = ref(false);
const configs = ref<SystemConfigDTO[]>([]);
const dictItems = ref<SystemDictItemDTO[]>([]);
const dictTypes = computed(() => Array.from(new Set(dictItems.value.map((item) => item.dictCode))).map((typeCode) => ({
    typeCode, typeName: typeCode, itemCount: dictItems.value.filter((item) => item.dictCode === typeCode).length
})));
const curType = ref('');
const curTypeName = computed(() => dictTypes.value.find((t) => t.typeCode === curType.value)?.typeName ?? '');
const curItems = computed(() => dictItems.value.filter((item) => item.dictCode === curType.value).map((item) => ({
    itemValue: item.itemValue, itemLabel: item.itemName, sort: item.sortNo, enabled: item.status === 1
})));
function scopeName(scope: number) { return ({ 1: '全局', 2: '城市', 3: '仓库', 4: '供应商' } as Record<number, string>)[scope] || '-'; }
async function load() {
    loading.value = true;
    try {
        const [configResult, items] = await Promise.all([
            pageSystemConfigs({ pageNum: 1, pageSize: 200, keyword: kw.value }),
            listSystemDictItems()
        ]);
        configs.value = configResult.list;
        dictItems.value = items;
        if (!curType.value) curType.value = dictTypes.value[0]?.typeCode || '';
    } catch {
        configs.value = [];
        dictItems.value = [];
        ElMessage.error('基础配置加载失败');
    } finally {
        loading.value = false;
    }
}
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.b1-tabs { padding: 8px 20px 16px; }
.bar { display: flex; align-items: center; gap: 12px; margin: 4px 0 14px; }
.bar .add { margin-left: auto; }
.bar .tip { font-size: 12.5px; color: var(--b1-warn); }
.dtitle { font-size: 14px; font-weight: 650; }
.code { font-size: 12px; color: var(--b1-muted); font-family: var(--b1-mono, monospace); }
.dict { display: grid; grid-template-columns: 240px 1fr; gap: 18px; }
.dcol { border-right: 1px solid var(--b1-bd); padding-right: 8px; }
.dhead { padding: 6px 12px; font-size: 12px; font-weight: 600; color: var(--b1-muted); }
.dlist { list-style: none; margin: 0; padding: 0; }
.dlist li { display: flex; align-items: center; gap: 8px; padding: 10px 12px; border-radius: 10px; cursor: pointer; }
.dlist li:hover { background: var(--b1-panel2); }
.dlist li.on { background: color-mix(in srgb, var(--b1-pri) 12%, transparent); }
.dmeta { display: flex; flex-direction: column; flex: 1; b { font-size: 13.5px; font-weight: 600; } span { font-size: 11.5px; color: var(--b1-muted); } }
.dcnt { padding: 1px 8px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 20px; }
.dlist li.on .dcnt { color: var(--b1-pri); }
.lnk { font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk:hover { text-decoration: underline; }
</style>
