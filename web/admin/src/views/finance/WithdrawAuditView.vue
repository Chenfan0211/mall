<template>
  <section>
    <h1 class="page-title">提现审核</h1>
    <el-alert type="info" :closable="false" class="tip">
      <template #title><BIcon name="Lock" :size="14" /> 押金不可提现；提现需财务审核，团长账户不得透支——余额与透支校验由后端风控执行</template>
    </el-alert>
    <div class="panel">
      <BFilterBar>
        <el-input v-model="filter.keyword" placeholder="提现单号/收款人" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
        <el-select v-model="filter.subjectType" placeholder="申请主体" clearable style="width: 130px">
          <el-option v-for="(v, k) in subjectMap" :key="k" :label="v" :value="Number(k)" />
        </el-select>
        <el-select v-model="filter.auditStatus" placeholder="审核状态" clearable style="width: 130px">
          <el-option v-for="(v, k) in auditMap" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <template #actions>
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
        </template>
      </BFilterBar>
      <div class="phead"><b>提现申请</b><span class="cnt">共 {{ total }} 单 · 押金不可提现</span></div>
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column prop="withdrawNo" label="提现单号" width="180" />
        <el-table-column label="收款人" width="130"><template #default="{ row }">{{ row.receiveAccountName || '—' }}</template></el-table-column>
        <el-table-column label="主体" width="90"><template #default="{ row }"><span class="tp">{{ subjectMap[row.subjectType] || '类型' + row.subjectType }}</span></template></el-table-column>
        <el-table-column label="收款账号" width="150"><template #default="{ row }"><span class="mono">{{ row.receiveAccountNo || '—' }}</span></template></el-table-column>
        <el-table-column label="提现金额" width="120"><template #default="{ row }"><span class="mono strong">¥{{ fmtAmt(row.withdrawAmount) }}</span></template></el-table-column>
        <el-table-column label="审核" width="90"><template #default="{ row }"><BTag :text="auditMap[row.auditStatus]?.text || String(row.auditStatus)" :type="auditMap[row.auditStatus]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="转账" width="90"><template #default="{ row }"><BTag :text="payMap[row.payStatus]?.text || String(row.payStatus)" :type="payMap[row.payStatus]?.type || 'pri'" /></template></el-table-column>
        <el-table-column label="申请时间" width="140"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <template v-if="row.auditStatus === 10">
              <span v-perm="'finance:withdraw:approve'" class="lnk" @click="audit(row, '通过')">通过</span>
              <span v-perm="'finance:withdraw:approve'" class="lnk lnk--danger" @click="audit(row, '驳回')">驳回</span>
            </template>
            <span v-if="row.auditStatus === 20 && row.payStatus !== 30" v-perm="'finance:withdraw:pay'" class="lnk" @click="pay(row)">转账</span>
            <span v-if="row.auditRemark" class="lnk lnk--muted" @click="showRemark(row)">备注</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination layout="prev, pager, next, total" :total="total" :page-size="query.pageSize" :current-page="query.pageNum" @current-change="onPage" />
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageWithdraws, type WithdrawApplyDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<WithdrawApplyDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; subjectType?: number; auditStatus?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });

// fin_withdraw_apply.subject_type 1供应商 2自提点 3团长 4平台
const subjectMap: Record<number, string> = { 1: '供应商', 2: '自提点', 3: '团长', 4: '平台' };
// fin_withdraw_apply.audit_status 10待审核 20通过 30驳回 40撤回
const auditMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待审核', type: 'warn' },
    20: { text: '已通过', type: 'ok' },
    30: { text: '已驳回', type: 'danger' },
    40: { text: '已撤回', type: 'pri' }
};
// fin_withdraw_apply.pay_status 10待打款 20处理中 30成功 40失败
const payMap: Record<number, { text: string; type: 'pri' | 'ok' | 'warn' | 'danger' }> = {
    10: { text: '待打款', type: 'warn' },
    20: { text: '处理中', type: 'pri' },
    30: { text: '已成功', type: 'ok' },
    40: { text: '已失败', type: 'danger' }
};
function fmt(s?: string) { return s ? s.replace('T', ' ').slice(0, 16) : '—'; }
function fmtAmt(a?: string | number) { return a === undefined || a === null ? '0.00' : Number(a).toFixed(2); }

async function load() {
    loading.value = true;
    try {
        const res = await pageWithdraws({ ...query, keyword: filter.keyword, subjectType: filter.subjectType, auditStatus: filter.auditStatus });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('提现申请加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.subjectType = undefined; filter.auditStatus = undefined; query.pageNum = 1; load(); }

// 提现审核/转账为资金高风险动作，写接口未就绪：仅二次确认，不伪造成功态
function audit(row: WithdrawApplyDTO, label: string) {
    ElMessageBox.confirm(`确认${label}提现「${row.withdrawNo}」金额 ¥${fmtAmt(row.withdrawAmount)}？`, `${label}确认`, { type: 'warning' })
        .then(() => ElMessage.info(`${label}动作已提交（提现审核写接口待接入，未变更后端状态）`)).catch(() => {});
}
function pay(row: WithdrawApplyDTO) {
    ElMessageBox.confirm(`确认对「${row.withdrawNo}」发起转账 ¥${fmtAmt(row.withdrawAmount)}？`, '转账确认', { type: 'warning' })
        .then(() => ElMessage.info('转账已提交（打款写接口待接入，未变更后端状态）')).catch(() => {});
}
function showRemark(row: WithdrawApplyDTO) { ElMessageBox.alert(row.auditRemark || '—', `审核备注 · ${row.withdrawNo}`, { type: 'info' }); }
onMounted(load);
</script>

<style scoped lang="scss">
.tip { margin-bottom: 16px; }
.tip :deep(.el-alert__title) { display: flex; align-items: center; gap: 6px; }
.panel { overflow: hidden; background: var(--b1-panel); border: 1px solid var(--b1-bd); border-radius: var(--b1-rad-lg); box-shadow: var(--b1-sh2); }
.phead { display: flex; align-items: center; gap: 10px; padding: 16px 20px; b { font-size: 15px; font-weight: 650; } .cnt { padding: 2px 9px; font-size: 12px; color: var(--b1-muted); background: var(--b1-panel2); border: 1px solid var(--b1-bd); border-radius: 7px; } }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk--muted { color: var(--b1-muted); }
.lnk:hover { text-decoration: underline; }
.tp { padding: 1px 7px; font-size: 11px; color: var(--b1-muted); background: var(--b1-panel2); border-radius: 6px; }
.pager { display: flex; justify-content: flex-end; padding: 14px 20px; }
</style>
