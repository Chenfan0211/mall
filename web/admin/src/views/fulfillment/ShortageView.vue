<template>
  <section>
    <h1 class="page-title">缺货处理</h1>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="缺货单号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option v-for="(v, k) in statusMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>缺货清单</b><span class="cnt">共 {{ total }} 条</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="stockoutNo" label="缺货单号" width="210" />
        <el-table-column label="团期" width="100"><template #default="{ row }">{{ row.periodId }}</template></el-table-column>
        <el-table-column label="SKU" width="100"><template #default="{ row }">{{ row.skuId ?? '—' }}</template></el-table-column>
        <el-table-column label="仓库" width="90"><template #default="{ row }">{{ row.warehouseId ?? '—' }}</template></el-table-column>
        <el-table-column label="缺货数量" width="100"><template #default="{ row }"><span class="mono strong danger">{{ row.shortageQty }}</span></template></el-table-column>
        <el-table-column label="已处理" width="90"><template #default="{ row }"><span class="mono">{{ row.handledQty ?? 0 }}</span></template></el-table-column>
        <el-table-column prop="reason" label="原因" min-width="130" show-overflow-tooltip />
        <el-table-column label="状态" width="100"><template #default="{ row }"><BTag :text="statusMap[row.status]?.text || String(row.status)" :type="statusMap[row.status]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 10 || row.status === 20">
              <span v-perm="'trade:stockout'" class="lnk" @click="handle(row)">处理</span>
              <span v-perm="'trade:stockout'" class="lnk lnk--danger" @click="toException(row)">转异常</span>
            </template>
            <span v-else class="none">已结束</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          layout="prev, pager, next, total"
          :total="total"
          :page-size="query.pageSize"
          :current-page="query.pageNum"
          @current-change="onPage"
        />
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRouter } from 'vue-router';
import { BFilterBar, BTag } from '@/components/common';
import { pageStockouts, type StockoutDTO } from '@/api/dashboard';

const router = useRouter();
const loading = ref(false);
const rows = ref<StockoutDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; status?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });

// stockout status 10待处理 20处理中 30已处理 40已关闭
const statusMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待处理', type: 'warn' },
    20: { text: '处理中', type: 'pri' },
    30: { text: '已处理', type: 'ok' },
    40: { text: '已关闭', type: 'pri' }
};

async function load() {
    loading.value = true;
    try {
        const res = await pageStockouts({ ...query, keyword: filter.keyword, status: filter.status });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('缺货清单加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.status = undefined; query.pageNum = 1; load(); }

// 处理缺货涉及库存/资金调整，为高风险动作，接口就绪前仅二次确认提示，不伪造成功态
function handle(row: StockoutDTO) {
    ElMessageBox.confirm(`处理缺货单「${row.stockoutNo}」（退款/补发/部分履约）？`, '缺货处理', { type: 'warning' })
        .then(() => ElMessage.info('缺货处理待接 /trade/stockouts/{id}/handle 接口')).catch(() => {});
}
// 转异常中心：真实跳转到已联调的异常中心页面
function toException(row: StockoutDTO) {
    ElMessageBox.confirm(`将缺货单「${row.stockoutNo}」转入异常中心跟进？`, '转异常', { type: 'warning' })
        .then(() => router.push('/operation/exception')).catch(() => {});
}
onMounted(load);
</script>

<style scoped lang="scss">
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.danger { color: var(--b1-danger); }
.none { color: var(--b1-muted); }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
