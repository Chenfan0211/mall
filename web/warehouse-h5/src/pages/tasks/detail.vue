<template>
  <view
    class="page phone-shell detail-page"
    :class="{
      'purchase-detail-page': task && task.role === 'buyer',
      'receiver-pending-detail-page': isReceiverGoodsDetail
    }"
  >
    <view v-if="isReceiverGoodsDetail" class="receiver-pending-top">
      <view class="status-row receiver-pending-status">
        <text>14:49</text>
        <text>WiFi 80%</text>
      </view>
      <view class="receiver-pending-titlebar">
        <button class="back-btn" @click="goBack">‹</button>
        <text class="receiver-pending-title">任务详情</text>
        <text v-if="task" class="status-pill" :class="task.statusTone">{{ task.status }}</text>
      </view>
    </view>

    <view v-else class="warehouse-top detail-top">
      <view class="status-row">
        <button class="back-btn" @click="goBack">‹</button>
        <text>{{ modeTitle }}</text>
      </view>
      <view class="detail-title-row">
        <view>
          <text class="eyebrow">{{ profile.name }}作业</text>
          <text class="title">{{ headerTitle }}</text>
          <text class="subtle">{{ headerSub }}</text>
        </view>
        <text v-if="task" class="status-pill" :class="task.statusTone">{{ task.status }}</text>
        <text v-else-if="driverOrder" class="status-pill" :class="driverOrder.statusTone">{{ driverOrder.status }}</text>
        <text v-else-if="returnOrder" class="status-pill" :class="returnOrder.statusTone">{{ returnOrder.status }}</text>
      </view>
    </view>

    <template v-if="driverOrder">
      <view class="section driver-summary">
        <view class="driver-grid">
          <view><text>{{ driverOrder.stationCount }}</text><text>门店</text></view>
          <view><text>{{ driverOrder.cargoCount }}</text><text>货物</text></view>
          <view><text>{{ driverOrder.returnCount }}</text><text>退货</text></view>
          <view><text>{{ driverOrder.distance }}</text><text>路程</text></view>
        </view>
        <view class="detail-grid mt">
          <view><text>车辆</text><text>{{ driverOrder.vehicle }}</text></view>
          <view><text>出库单</text><text>{{ driverOrder.outboundNo }}</text></view>
          <view><text>装车回执</text><text>{{ driverOrder.handoverNo }}</text></view>
          <view><text>截止</text><text>{{ driverOrder.deadline }}</text></view>
        </view>
        <view class="action-row">
          <button class="plain" @click="showReceipt">装车回执</button>
          <button v-if="driverOrder.status === '待发车'" class="primary" @click="startDriverDelivery">确认发车</button>
          <text v-else class="subtle">发车已确认</text>
        </view>
      </view>

      <view class="section">
        <view class="section-head">
          <view>
            <text class="section-title">配送门店</text>
          </view>
        </view>
        <view class="driver-mode-tabs">
          <button :class="{ active: driverDetailMode === 'list' }" @click="driverDetailMode = 'list'">列表模式</button>
          <button :class="{ active: driverDetailMode === 'map' }" @click="driverDetailMode = 'map'">地图模式</button>
        </view>
        <view v-if="driverDetailMode === 'map'" class="driver-map-mode">
          <view class="driver-map-card">
            <view class="driver-map-card-head">
              <view>
                <text>{{ driverOrder.routeName }}</text>
                <text>{{ driverOrder.warehouseAddress }} → {{ lastStationName }}</text>
              </view>
              <text>{{ driverOrder.distance }}</text>
            </view>
            <view class="driver-map-line">
              <view v-for="station in driverOrder.stations" :key="station.id" :class="{ done: station.status === '已完成', active: station.status === '已到达' || station.status === '配送中' }">
                <text>{{ station.index }}</text>
              </view>
            </view>
          </view>
          <view class="driver-map-stops">
            <view v-for="station in driverOrder.stations" :key="station.id" class="driver-map-stop">
              <text>{{ station.index }}. {{ station.name }}</text>
              <text>{{ station.distance }} · 配送 {{ station.deliveryQty }} · 退货 {{ station.returnQty }} · {{ station.status }}</text>
            </view>
          </view>
        </view>
        <view v-else class="station-list">
          <view v-for="station in driverOrder.stations" :key="station.id" class="station-card">
            <view class="task-head">
              <view>
                <text class="task-title">{{ station.index }}. {{ station.name }}</text>
                <text class="task-sub">{{ station.address }}</text>
              </view>
              <text class="status-pill" :class="station.statusTone">{{ station.status }}</text>
            </view>
            <view class="task-meta">
              <text>{{ station.distance }}</text>
              <text>配送 {{ station.deliveryQty }}</text>
              <text>退货 {{ station.returnQty }}</text>
            </view>
            <text v-if="station.abnormalNote" class="pending-strip">{{ station.abnormalNote }}</text>
            <view class="action-grid compact">
              <button class="plain" @click="openGoods(station)">配送明细</button>
              <button v-if="station.status !== '已完成'" class="plain" @click="arriveDriverStation(station)">确认到站</button>
              <text v-else class="subtle">已到站</text>
            </view>
          </view>
        </view>
      </view>

      <view class="section">
        <text class="section-title">操作历史</text>
        <view class="log-list">
          <text v-for="log in driverOrder.logs" :key="log">{{ log }}</text>
        </view>
      </view>
    </template>

    <template v-else-if="returnOrder">
      <view class="section">
        <view class="detail-grid">
          <view><text>线路</text><text>{{ returnOrder.routeName }}</text></view>
          <view><text>自提点</text><text>{{ returnOrder.station }}</text></view>
          <view><text>退货数</text><text>{{ returnOrder.returnQty }}</text></view>
          <view><text>日期</text><text>{{ returnOrder.deliveryDate }}</text></view>
        </view>
        <text class="task-note">{{ returnOrder.contact }} · {{ returnOrder.address }}</text>
      </view>
      <view class="section">
        <text class="section-title">退货商品</text>
        <view class="goods-list">
          <view v-for="item in returnOrder.items" :key="item.id" class="goods-card compact-goods">
            <view class="goods-img blue">{{ item.title.slice(0, 1) }}</view>
            <view>
              <text class="task-title">{{ item.title }}</text>
              <text class="goods-line">{{ item.sku }} · {{ item.spec }}</text>
              <view class="qty-line"><text>计划 {{ item.expected }}{{ item.unit }}</text><text>实交 {{ item.actual }}{{ item.unit }}</text></view>
            </view>
          </view>
        </view>
        <button class="primary full-btn" disabled>暂不可操作</button>
      </view>
    </template>

    <template v-else-if="task">
      <view v-if="mode === 'purchaseReceipt'" class="section receipt-section">
        <view class="section-head">
          <view>
            <text class="section-title">入库图片</text>
          </view>
        </view>
        <view class="empty-panel"><text>暂无入库图片</text></view>
        <view class="receipt-mini">
          <view><text>采购单号</text><text>{{ task.sourceNo }}</text></view>
          <view><text>入库仓库</text><text>{{ task.warehouse }}</text></view>
          <view><text>配送时间</text><text>{{ task.due }}</text></view>
          <view><text>入库数量</text><text>{{ task.actualQty || task.plannedQty }} / {{ task.plannedQty }}</text></view>
        </view>
      </view>

      <view v-if="mode === 'loadingReceipt'" class="section receipt-section">
        <view class="section-head">
          <view>
            <text class="section-title">装车完成回执</text>
          </view>
        </view>
        <view class="receipt-mini">
          <view><text>装车单</text><text>{{ task.currentNo }}</text></view>
          <view><text>出库单</text><text>{{ task.sourceNo }}</text></view>
          <view><text>装车月台</text><text>{{ task.location }}</text></view>
          <view><text>线路</text><text>{{ task.route }}</text></view>
        </view>
        <view class="receipt-stamp">
          <text>装车回执</text>
          <text>{{ task.receiptNo || '暂无' }}</text>
        </view>
      </view>

      <template v-if="task.role === 'buyer'">
        <view class="section purchase-detail-section purchase-overview-section">
          <view class="purchase-form warehouse-purchase-form">
            <view class="warehouse-purchase-field">
              <text>仓库名称</text>
              <view v-if="mode === 'purchaseCreate'">暂无</view>
              <view v-else>{{ task.warehouse }}</view>
            </view>
            <view class="warehouse-purchase-field">
              <text>配送时间</text>
              <view v-if="mode === 'purchaseCreate'">暂无</view>
              <view v-else>{{ task.due }}</view>
            </view>
          </view>
          <view class="warehouse-purchase-meta">
            <text>{{ task.currentNo }}</text>
            <text>{{ task.type }}</text>
            <text>{{ profile.account }}</text>
          </view>
          <view class="purchase-kpi-strip">
            <view><text>{{ task.items.length }}</text><text>SKU</text></view>
            <view><text>{{ task.plannedQty }}</text><text>计划数量</text></view>
            <view :class="{ danger: quantityDiff > 0 }"><text>{{ quantityDiff }}</text><text>差异数量</text></view>
          </view>
        </view>

        <view v-if="mode === 'purchaseCreate'" class="section purchase-detail-section empty-panel">
          <text class="section-title">采购创建暂不可操作</text>
        </view>

        <view v-else class="section purchase-detail-section purchase-goods-section">
          <view class="warehouse-purchase-section-head">
            <text class="section-title">采购单商品</text>
            <text class="status-pill" :class="task.statusTone">{{ task.status }}</text>
          </view>
          <view class="warehouse-purchase-list">
            <view v-for="item in task.items" :key="item.id" class="warehouse-purchase-item">
              <view class="warehouse-detail-img goods-img" :class="item.imageTone">{{ item.title.slice(0, 1) }}</view>
              <view class="warehouse-purchase-info">
                <view class="warehouse-purchase-title-line">
                  <text class="warehouse-purchase-title">{{ item.title }}</text>
                </view>
                <text class="warehouse-purchase-summary">{{ item.sku }} · {{ item.spec }}</text>
                <view class="warehouse-purchase-fields">
                  <text><text>条码</text>{{ item.barcode }}</text>
                  <text><text>库位</text>{{ item.location }}</text>
                </view>
                <view class="warehouse-purchase-tags">
                  <text>计划 {{ item.planQty }}{{ item.unit }}</text>
                  <text>实际 {{ item.actualQty }}{{ item.unit }}</text>
                </view>
              </view>
            </view>
          </view>
        </view>

        <view v-if="mode !== 'purchaseReceipt'" class="purchase-floating-action">
          <button class="plain" @click="goTasks">返回任务</button>
          <button
            class="primary warehouse-action-btn"
            :disabled="!isReadAction(task.primaryAction)"
            @click="openTaskReceipt(task.primaryAction)"
          >{{ isReadAction(task.primaryAction) ? task.primaryAction : '暂不可操作' }}</button>
        </view>
      </template>

      <template v-else>
      <view class="section task-basic-section">
        <view class="section-head">
          <view>
            <text class="section-title">任务基础信息</text>
          </view>
        </view>
        <view v-if="isReceiverGoodsDetail" class="pending-basic-list">
          <view v-for="row in receiverPendingBasicRows" :key="row.label">
            <text>{{ row.label }}</text>
            <text>{{ row.value }}</text>
          </view>
        </view>
        <view v-else class="detail-grid">
          <view><text>任务单号</text><text>{{ task.currentNo }}</text></view>
          <view><text>来源单据</text><text>{{ task.sourceNo }}</text></view>
          <view><text>当前单据</text><text>{{ task.currentNo }}</text></view>
          <view><text>仓库</text><text>{{ task.warehouse }}</text></view>
          <view><text>库位/线路</text><text>{{ task.route || task.location }}</text></view>
          <view><text>处理人</text><text>{{ profile.account }}</text></view>
          <view><text>更新时间</text><text>{{ task.updatedAt }}</text></view>
        </view>
        <view v-if="!isReceiverGoodsDetail" class="quantity-confirm">
          <view>
            <text>{{ task.plannedQty }}</text>
            <text>计划数量</text>
          </view>
          <view>
            <text>{{ task.actualQty }}</text>
            <text>实际数量</text>
          </view>
          <view :class="{ danger: quantityDiff > 0 }">
            <text>{{ quantityDiff }}</text>
            <text>差异数量</text>
          </view>
        </view>
        <text v-if="task.submitPending" class="pending-strip">提交结果待确认：{{ task.submitPendingAction }}，请等待系统回写，避免重复提交。</text>
      </view>

      <view v-if="mode === 'receiveArea' && !isReceiverGoodsDetail" class="section empty-panel">
        <text class="section-title">接单暂不可操作</text>
      </view>

      <view v-if="mode === 'purchaseCreate'" class="section empty-panel">
        <text class="section-title">采购创建暂不可操作</text>
      </view>

      <view class="section task-goods-section">
        <view class="section-head">
          <view>
            <text class="section-title">{{ goodsSectionTitle }}</text>
          </view>
        </view>
        <view class="task-goods-list">
          <view v-for="item in task.items" :key="item.id" class="task-goods-row">
            <view class="task-goods-img" :class="item.imageTone">{{ item.title.slice(0, 1) }}</view>
            <view class="task-goods-main">
              <text class="task-goods-title">{{ item.title }}</text>
              <text class="task-goods-line">存储方式：{{ item.spec }}</text>
              <text class="task-goods-line">库位：{{ item.location }}</text>
              <text class="task-goods-barcode">{{ item.barcode }}</text>
            </view>
            <view class="task-goods-qty">
              <view>
                <text>{{ isReceiverGoodsDetail ? '应收' : '应拣' }}</text>
                <text>{{ item.planQty }}{{ item.unit }}</text>
              </view>
              <view>
                <text>{{ isReceiverGoodsDetail ? '已收' : '已拣' }}</text>
                <text>{{ item.actualQty }}{{ item.unit }}</text>
              </view>
            </view>
            <view v-if="editableQty" class="qty-editor task-goods-editor">
              <button disabled>-</button>
              <input :value="item.actualQty" type="number" disabled />
              <button disabled>+</button>
            </view>
            <view v-if="mode === 'receiveScan'" class="location-actions task-goods-actions">
              <button class="plain mini-btn" disabled>暂不可操作</button>
            </view>
            <view v-if="mode === 'pickShortage' && item.stationDemand" class="shortage-list task-goods-shortage">
              <view v-for="row in item.stationDemand" :key="row.station" class="shortage-row">
                <view><text>{{ row.station }}</text><text>{{ row.route }} · 缺 {{ row.shortage }}{{ item.unit }}</text></view>
                <input :value="row.marked" type="number" disabled />
              </view>
            </view>
          </view>
        </view>
      </view>
      </template>

      <view v-if="mode === 'receiveQuality'" class="section quality-card">
        <text class="section-title">上传质检凭证</text>
        <view class="empty-panel"><text>暂不可操作</text></view>
      </view>
    </template>

    <view v-else class="section empty-panel">
      <text class="section-title">单据不存在</text>
      <text class="section-sub">请从任务列表重新进入。</text>
      <button class="primary" @click="goTasks">返回任务</button>
    </view>

    <view v-if="showReceiveAcceptButton" class="detail-floating-action">
      <button class="primary warehouse-action-btn action-accept" disabled>暂不可操作</button>
    </view>

    <WarehouseBottomNav v-if="task || driverOrder || returnOrder" :active="returnOrder ? 'stock' : 'tasks'" :role="profile.key" />
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import WarehouseBottomNav from '@/components/WarehouseBottomNav.vue';
import {
    getCurrentRole,
    getRoleProfile,
    loadWarehouseDashboard,
    type DriverStation,
    type RoleProfile,
    type WarehouseDriverOrder,
    type WarehouseReturnOrder,
    type WarehouseTask
} from '@/stores/warehouse';
import { arriveStation, startDelivery } from '@/api/wms';
import { getWarehouseSession } from '@/stores/warehouse';

const id = ref('');
const mode = ref('');
const profile = ref<RoleProfile>(getRoleProfile());
const task = ref<WarehouseTask | null>(null);
const driverOrder = ref<WarehouseDriverOrder | null>(null);
const returnOrder = ref<WarehouseReturnOrder | null>(null);
const driverDetailMode = ref<'list' | 'map'>('list');

const modeTitle = computed(() => {
    if (driverOrder.value) return '配送门店详情';
    if (returnOrder.value) return '退货详情';
    if (isReceiverGoodsDetail.value) return '商品明细';
    if (task.value?.role === 'buyer') return mode.value === 'purchaseCreate' ? '新建采购单' : '采购单详情';
    const map: Record<string, string> = {
        receiveArea: '选择库区',
        receiveScan: '扫码库位',
        receiveQuality: '质检凭证',
        pickWork: '拣货作业',
        pickShortage: '履约缺货',
        recheckWork: '装车作业',
        loadingReceipt: '装车回执',
        purchaseReceipt: '入库回执',
        managerPutaway: '上架处理',
        purchaseCreate: '新建采购单'
    };
    return map[mode.value] || '任务详情';
});

const headerTitle = computed(() => {
    if (driverOrder.value) return driverOrder.value.routeName;
    if (returnOrder.value) return returnOrder.value.station;
    if (isReceiverGoodsDetail.value) return '商品明细';
    if (task.value?.role === 'buyer') return mode.value === 'purchaseCreate' ? '采购单商品' : task.value.currentNo;
    return task.value?.title || '任务详情';
});
const headerSub = computed(() => driverOrder.value?.id || returnOrder.value?.id || (task.value ? `${task.value.currentNo} · ${task.value.sourceNo}` : ''));
const lastStationName = computed(() => {
    const stations = driverOrder.value?.stations || [];
    return stations[stations.length - 1]?.name || '暂无';
});
const editableQty = computed(() => ['receiveScan', 'pickWork', 'recheckWork', 'managerPutaway'].includes(mode.value));
const goodsSectionTitle = computed(() => {
    if (mode.value === 'pickShortage') return '履约缺货商品';
    if (mode.value === 'recheckWork') return '装车商品明细';
    if (mode.value === 'managerPutaway') return '上架商品明细';
    return '商品明细';
});
const quantityDiff = computed(() => Math.abs(Number(task.value?.plannedQty || 0) - Number(task.value?.actualQty || 0)));
const isReceiverPendingDetail = computed(() => task.value?.role === 'receiver' && task.value.status === '待接单');
const isReceiverGoodsDetail = computed(() => task.value?.role === 'receiver' && (mode.value === 'receiverGoods' || task.value.status === '待接单'));
const showReceiveAcceptButton = computed(() => task.value?.role === 'receiver' && task.value.status === '待接单' && mode.value !== 'receiverGoods');
const receiverPendingBasicRows = computed(() => {
    const row = task.value;
    if (!row) return [];
    const hasDoneTime = /已收货|已完成|已关闭/.test(row.status) && Boolean(row.updatedAt && row.updatedAt !== '暂无');
    const diffNote = String(row.diffNote || '').trim();
    const hasRealDiff = row.statusTone === 'red' || /异常|质检|差异/.test(row.status);
    const rows = [
        { label: '任务单号', value: row.currentNo },
        { label: '库区/库位', value: row.location || row.area || '暂无' },
        { label: '数量', value: `${Number(row.actualQty || 0)}/${Number(row.plannedQty || 0)}` },
        { label: '状态', value: row.status },
        { label: '处理人', value: row.assignedTo || profile.value.account || '暂无' },
        { label: '创建时间', value: row.date || row.updatedAt || '暂无' },
        hasDoneTime ? { label: '完成时间', value: row.updatedAt } : null,
        hasRealDiff && diffNote && diffNote !== '暂无' && diffNote !== '无差异' ? { label: '差异原因', value: diffNote } : null
    ];
    return rows.filter((item): item is { label: string; value: string | number } => Boolean(item));
});

async function loadData() {
    const role = getCurrentRole();
    profile.value = getRoleProfile(role);
    task.value = null;
    driverOrder.value = null;
    returnOrder.value = null;
    try {
        const dashboard = await loadWarehouseDashboard(role);
        profile.value = dashboard.profile;
        task.value = dashboard.tasks.find((item) => item.id === id.value || item.currentNo === id.value || item.sourceNo === id.value) || null;
        driverOrder.value = dashboard.driverOrders.find((item) => item.id === id.value) || null;
        returnOrder.value = dashboard.returnOrders.find((item) => item.id === id.value) || null;
    } catch (error) {
        console.error('[warehouse-h5] 任务详情加载失败', error);
    }

    if (!mode.value) {
        mode.value = inferMode();
    }
}

function inferMode() {
    if (driverOrder.value) return 'driverDelivery';
    if (!task.value) return '';
    if (profile.value.key === 'manager') return 'managerPutaway';
    if (task.value.role === 'receiver') return task.value.status === '待接单' ? 'receiveArea' : 'receiveScan';
    if (task.value.role === 'picker') return /履约缺货/.test(task.value.status) ? 'pickShortage' : 'pickWork';
    if (task.value.role === 'recheck') return 'recheckWork';
    if (task.value.role === 'manager') return 'managerPutaway';
    if (task.value.role === 'buyer' && task.value.status === '草稿') return 'purchaseCreate';
    return '';
}

function goBack() {
    const pages = getCurrentPages();
    if (pages.length > 1) {
        uni.navigateBack();
        return;
    }
    goTasks();
}

function goTasks() {
    uni.switchTab({ url: '/pages/tasks/index' });
}

function isReadAction(action: string) {
    return /查看|跟踪/.test(action);
}

function openTaskReceipt(action: string) {
    if (!task.value) return;
    if (action === '查看入库回执') {
        mode.value = 'purchaseReceipt';
        return;
    }
    if (action === '查看装车回执') {
        mode.value = 'loadingReceipt';
        return;
    }
    uni.showModal({
        title: action,
        content: task.value.logs.length ? task.value.logs.join('\n') : '暂无记录',
        showCancel: false
    });
}

function openGoods(station: DriverStation) {
    const total = station.goods.reduce((sum, item) => sum + item.expected, 0);
    uni.showModal({
        title: `${station.name}配送明细`,
        content: `共 ${station.goods.length} 个商品，计划 ${total} 件。按商品、SKU和数量记录。`,
        showCancel: false
    });
}

function showReceipt() {
    if (!driverOrder.value) return;
    uni.showModal({
        title: '装车回执',
        content: `${driverOrder.value.handoverNo} · ${driverOrder.value.handoverStatus} · ${driverOrder.value.outboundNo}`,
        showCancel: false
    });
}

async function startDriverDelivery() {
    if (!driverOrder.value) return;
    const accountId = Number(getWarehouseSession().accountId || 0);
    if (!accountId) { uni.showToast({ title: '登录主体缺少操作账号', icon: 'none' }); return; }
    try {
        await startDelivery(Number(driverOrder.value.id), { accountId, idempotentKey: `warehouse-delivery-start-${driverOrder.value.id}` });
        uni.showToast({ title: '已确认发车', icon: 'success' });
        await loadData();
    } catch (error) { console.error('[warehouse-h5] 发车失败', error); }
}

async function arriveDriverStation(station: DriverStation) {
    if (!driverOrder.value) return;
    const accountId = Number(getWarehouseSession().accountId || 0);
    if (!accountId) { uni.showToast({ title: '登录主体缺少操作账号', icon: 'none' }); return; }
    try {
        await arriveStation(Number(station.id), { accountId, idempotentKey: `warehouse-station-arrive-${station.id}` });
        uni.showToast({ title: '已确认到站', icon: 'success' });
        await loadData();
    } catch (error) { console.error('[warehouse-h5] 到站失败', error); }
}

onLoad((query) => {
    id.value = typeof query.id === 'string' ? query.id : '';
    mode.value = typeof query.mode === 'string' ? query.mode : '';
    void loadData();
});

onShow(() => {
    void loadData();
});
</script>
