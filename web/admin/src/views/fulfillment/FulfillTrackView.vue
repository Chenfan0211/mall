<template>
  <section>
    <h1 class="page-title">履约跟踪</h1>
    <div class="panel bar">
      <BFilterBar>
        <el-input v-model="kw" placeholder="订单号/跟踪单号/订单ID" clearable style="width: 240px" />
        <template #actions>
          <el-button @click="kw = ''">重置</el-button>
          <el-button type="primary" :loading="loading" @click="load">刷新</el-button>
        </template>
      </BFilterBar>
    </div>

    <div v-loading="loading">
      <el-empty v-if="!groups.length && !loading" description="暂无履约轨迹" :image-size="90" />
      <div v-for="g in groups" :key="g.orderId" class="panel">
        <div class="phead">
          <b><BIcon name="Route" :size="18" /> 订单 {{ g.orderNo || g.orderId }}</b>
          <span class="cnt">{{ g.nodes.length }} 个节点</span>
        </div>
        <div class="track">
          <div v-for="(n, i) in g.nodes" :key="n.id" class="node" :class="n.state">
            <div v-if="i !== 0" class="node__line" />
            <div class="node__dot"><BIcon :name="iconOf(n.nodeType)" :size="18" /></div>
            <div class="node__body">
              <div class="node__t">{{ n.nodeName }}</div>
              <div class="node__d">{{ n.remark || '—' }}</div>
              <div v-if="n.createTime" class="node__time">{{ fmt(n.createTime) }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index.mjs';
import { computed, onMounted, ref } from 'vue';
import { BFilterBar, BIcon } from '@/components/common';
import { listFulfillmentTracks, type FulfillmentTrackDTO } from '@/api/dashboard';

const loading = ref(false);
const kw = ref('');
const tracks = ref<FulfillmentTrackDTO[]>([]);

// nodeType 1待支付 2待采购 3待入库 4待分拣 5待配送 6待自提 7已自提/完成 —— nodeName 由后端自带，此处仅配图标
function iconOf(t: number): string {
    return ({ 1: 'FileText', 2: 'ShoppingCart', 3: 'PackageCheck', 4: 'Boxes', 5: 'Truck', 6: 'Store', 7: 'CircleCheck' } as Record<number, string>)[t] || 'Circle';
}
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : ''; }

type Group = { orderId: number; orderNo?: string; nodes: (FulfillmentTrackDTO & { state: 'done' | 'doing' })[] };

const groups = computed<Group[]>(() => {
    const k = kw.value.trim();
    const filtered = k
        ? tracks.value.filter((t) => t.trackNo.includes(k) || (t.bizNo || '').includes(k) || String(t.orderId).includes(k))
        : tracks.value;
    const map = new Map<number, FulfillmentTrackDTO[]>();
    filtered.forEach((t) => { const arr = map.get(t.orderId) || []; arr.push(t); map.set(t.orderId, arr); });
    return Array.from(map.entries()).map(([orderId, list]) => {
        const sorted = [...list].sort((a, b) => a.nodeType - b.nodeType);
        const lastIdx = sorted.length - 1;
        return {
            orderId,
            orderNo: sorted[lastIdx]?.bizNo,
            // 已记录节点均为已发生（done）；末节点若非终态(7)则视为当前进行中(doing)
            nodes: sorted.map((n, i) => ({ ...n, state: (i === lastIdx && n.nodeType !== 7 ? 'doing' : 'done') as 'done' | 'doing' }))
        };
    });
});

async function load() {
    loading.value = true;
    try {
        tracks.value = await listFulfillmentTracks();
    } catch {
        ElMessage.error('履约轨迹加载失败');
    } finally {
        loading.value = false;
    }
}
onMounted(load);
</script>

<style scoped lang="scss">
.panel { margin-bottom: 20px; overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.bar { padding: 16px 20px; }
.phead { display: flex; align-items: center; justify-content: space-between; padding: 16px 20px; b { display: flex; align-items: center; gap: 8px; font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.track { display: flex; padding: 8px 20px 28px; overflow-x: auto; }
.node { position: relative; flex: 1 0 150px; display: flex; flex-direction: column; align-items: center; text-align: center; }
.node__line { position: absolute; top: 21px; left: -50%; width: 100%; height: 2px; background: var(--b1-bd2); z-index: 0; }
.node.done .node__line, .node.doing .node__line { background: var(--b1-pri); }
.node__dot { position: relative; z-index: 1; display: grid; place-items: center; width: 44px; height: 44px; margin-bottom: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 2px solid var(--b1-bd2); border-radius: 50%; }
.node.done .node__dot { color: #fff; background: var(--b1-ok); border-color: var(--b1-ok); }
.node.doing .node__dot { color: #fff; background: var(--b1-pri); border-color: var(--b1-pri); box-shadow: 0 0 0 4px var(--b1-pri-soft); }
.node__t { font-size: 13.5px; font-weight: 650; color: var(--b1-text); }
.node__d { margin-top: 4px; font-size: 12.5px; color: var(--b1-muted); max-width: 160px; }
.node__time { margin-top: 4px; font-size: 11.5px; color: var(--b1-muted); }
</style>
