<template>
  <el-drawer :model-value="modelValue" :title="period?.periodName" size="620px" @update:model-value="$emit('update:modelValue', $event)">
    <div v-if="period" class="pd">
      <el-tabs v-model="tab">
        <el-tab-pane label="基础信息" name="base">
          <dl class="kv">
            <div><dt>团期编号</dt><dd>{{ period.periodNo }}</dd></div>
            <div><dt>城市</dt><dd>{{ cityName ? cityName(period.cityId) : period.cityId }}</dd></div>
            <div><dt>采购仓</dt><dd>{{ period.warehouseId ?? '—' }}</dd></div>
            <div><dt>售卖时段</dt><dd>{{ fmt(period.saleStartTime) }} ~ {{ fmt(period.saleEndTime) }}</dd></div>
            <div><dt>截团时间</dt><dd>{{ fmt(period.actualCutoffTime) || '—' }}</dd></div>
            <div><dt>配送日期</dt><dd>{{ (period.deliveryDate || '').slice(0, 10) || '—' }}</dd></div>
            <div><dt>库存模式</dt><dd>{{ period.stockMode === 2 ? '虚拟库存' : '仓库库存' }}</dd></div>
            <div><dt>状态</dt><dd><BTag :text="statusMap[period.status]?.text || String(period.status)" :type="statusMap[period.status]?.type || 'pri'" /></dd></div>
            <div v-if="period.publishTime"><dt>发布时间</dt><dd>{{ fmt(period.publishTime) }}</dd></div>
            <div v-if="period.createTime"><dt>创建时间</dt><dd>{{ fmt(period.createTime) }}</dd></div>
          </dl>
        </el-tab-pane>

        <el-tab-pane label="商品池" name="products">
          <el-empty description="商品池明细需团期详情接口（待接 /sale/periods/{id} 明细）" :image-size="90" />
        </el-tab-pane>

        <el-tab-pane label="城市价格" name="price">
          <el-empty description="城市价格需团期详情接口（待接团期城市价格明细）" :image-size="90" />
        </el-tab-pane>

        <el-tab-pane label="发布校验" name="check">
          <el-empty description="发布校验需团期发布校验接口（待接 /sale/periods/{id}/check）" :image-size="90" />
        </el-tab-pane>
      </el-tabs>
    </div>

    <template #footer>
      <el-button @click="$emit('update:modelValue', false)">关闭</el-button>
      <el-button v-if="period?.status === 10" v-perm="'sale:publish'" type="primary" @click="$emit('publish', period)">发布</el-button>
      <el-button v-if="period?.status === 20" v-perm="'sale:offline'" type="danger" plain @click="$emit('offline', period)">下架</el-button>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { BTag } from '@/components/common';
import { type PublishPeriodDTO } from '@/api/dashboard';

defineProps<{ modelValue: boolean; period?: PublishPeriodDTO; cityName?: (id?: number) => string }>();
defineEmits<{ 'update:modelValue': [boolean]; publish: [PublishPeriodDTO]; offline: [PublishPeriodDTO] }>();
const tab = ref('base');

// status 10待发布 20已发布 30已下架 40已过期
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待发布', type: 'warn' },
    20: { text: '已发布', type: 'ok' },
    30: { text: '已下架', type: 'pri' },
    40: { text: '已过期', type: 'danger' }
};
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : ''; }
</script>

<style scoped lang="scss">
.kv { margin: 0; > div { display: flex; padding: 11px 0; border-bottom: 1px solid var(--b1-bd); }
  dt { width: 100px; color: var(--b1-muted); font-size: 13px; } dd { margin: 0; font-size: 13px; font-weight: 500; } }
</style>
