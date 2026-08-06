<template>
  <div>
    <BFilterBar>
      <el-input v-model="filter.keyword" placeholder="商品名称/编号" clearable style="width: 200px" @keyup.enter="query.pageNum = 1; load()" />
      <el-select v-model="filter.auditStatus" placeholder="审核状态" clearable style="width: 140px">
        <el-option label="待审核" :value="10" /><el-option label="已通过" :value="20" /><el-option label="已驳回" :value="30" />
      </el-select>
      <el-select v-model="filter.saleStatus" placeholder="销售状态" clearable style="width: 140px">
        <el-option label="启用" :value="1" /><el-option label="停用" :value="2" />
      </el-select>
      <template #actions>
        <el-button @click="reset">重置</el-button>
        <el-button type="primary" :loading="loading" @click="query.pageNum = 1; load()">查询</el-button>
      </template>
    </BFilterBar>

    <el-table v-loading="loading" :data="rows" style="width: 100%">
      <el-table-column label="商品" min-width="240">
        <template #default="{ row }">
          <div class="prod">
            <el-image v-if="row.mainImageUrl" :src="imgSrc(row.mainImageUrl)" class="prod__img" fit="cover" />
            <span v-else class="prod__img prod__img--ph"><BIcon name="Image" :size="18" /></span>
            <div><div class="prod__n">{{ row.productName }}</div><div class="prod__no">{{ row.productNo }}</div></div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="供应商" width="110"><template #default="{ row }">{{ row.supplierId }}</template></el-table-column>
      <el-table-column label="展示类目" width="150"><template #default="{ row }">{{ catName(row.frontCategoryId) }}</template></el-table-column>
      <el-table-column label="城市" width="90"><template #default="{ row }">{{ cityName(row.cityId) }}</template></el-table-column>
      <el-table-column label="审核" width="100"><template #default="{ row }"><BTag :text="auditText[row.auditStatus] || row.auditStatus" :type="auditType(row.auditStatus)" /></template></el-table-column>
      <el-table-column label="销售" width="100"><template #default="{ row }"><BTag :text="row.saleStatus === 1 ? '启用' : '停用'" :type="row.saleStatus === 1 ? 'ok' : 'pri'" /></template></el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <span class="lnk" @click="openSpec(row)">规格</span>
          <span v-if="row.auditStatus === 10" v-perm="'product:audit'" class="lnk" @click="audit1(row, '通过')">通过</span>
          <span v-if="row.auditStatus === 10" v-perm="'product:audit'" class="lnk lnk--danger" @click="audit1(row, '驳回')">驳回</span>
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
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { BFilterBar, BTag, BIcon } from '@/components/common';
import { pageOperationProducts, pageCategories, type ProductDTO, type CategoryDTO } from '@/api/dashboard';

const loading = ref(false);
const rows = ref<ProductDTO[]>([]);
const total = ref(0);
const filter = reactive<{ keyword?: string; auditStatus?: number; saleStatus?: number }>({});
const query = reactive({ pageNum: 1, pageSize: 10 });

// audit_status 10待审核 20通过 30驳回
const auditText: Record<number, string> = { 10: '待审核', 20: '已通过', 30: '已驳回' };
function auditType(s: number): 'pri' | 'ok' | 'warn' | 'danger' { return s === 20 ? 'ok' : s === 30 ? 'danger' : 'warn'; }

// 展示类目：递归拍平 categories(type=1) 建 id→name 映射
const catMap = ref<Record<number, string>>({});
function flatten(list: CategoryDTO[], acc: Record<number, string>) {
    list.forEach((c) => { acc[c.id] = c.categoryName; if (c.children?.length) flatten(c.children, acc); });
}
function catName(id?: number) { return id ? catMap.value[id] ?? String(id) : '—'; }

// cityId 为国标行政区划码，映射本项目已知城市，未知回落显示码
const cityMap: Record<number, string> = { 440100: '广州', 440300: '深圳', 440400: '珠海' };
function cityName(id?: number) { return id ? cityMap[id] ?? String(id) : '—'; }

// 图片用相对路径：dev 走 vite /static 代理、生产与 nginx 同源，均避免跨域 ORB 拦截
function imgSrc(u: string) { return u; }

async function load() {
    loading.value = true;
    try {
        const res = await pageOperationProducts({ ...query, keyword: filter.keyword, auditStatus: filter.auditStatus, saleStatus: filter.saleStatus });
        rows.value = res.list;
        total.value = res.total;
    } catch {
        ElMessage.error('商品列表加载失败');
    } finally {
        loading.value = false;
    }
}
function onPage(p: number) { query.pageNum = p; load(); }
function reset() { filter.keyword = undefined; filter.auditStatus = filter.saleStatus = undefined; query.pageNum = 1; load(); }
function openSpec(row: ProductDTO) { ElMessage.info(`规格维护：${row.productName}（待接 SKU/规格接口）`); }
function audit1(row: ProductDTO, label: string) { ElMessage.info(`${label}：${row.productName}（待接商品审核接口）`); }

onMounted(async () => {
    try {
        const cats = await pageCategories({ categoryType: 1 });
        const acc: Record<number, string> = {};
        flatten(cats as CategoryDTO[], acc);
        catMap.value = acc;
    } catch { /* 类目映射失败不阻断列表 */ }
    load();
});
</script>

<style scoped lang="scss">
.prod { display: flex; align-items: center; gap: 10px; }
.prod__img { width: 38px; height: 38px; border-radius: 8px; }
.prod__img--ph { display: grid; place-items: center; color: var(--b1-muted); background: var(--b1-panel2); }
.prod__n { font-size: 13px; font-weight: 600; }
.prod__no { margin-top: 2px; font-size: 12px; color: var(--b1-muted); }
.lnk { margin-right: 12px; font-size: 13px; font-weight: 500; color: var(--b1-pri); cursor: pointer; }
.lnk--danger { color: var(--b1-danger); }
.lnk:hover { text-decoration: underline; }
.pager { display: flex; justify-content: flex-end; padding: 14px 0 4px; }
</style>
