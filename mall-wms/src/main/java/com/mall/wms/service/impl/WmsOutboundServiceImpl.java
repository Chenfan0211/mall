package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.DeliveryOrderDTO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.api.wms.dto.DriverSignRecordDTO;
import com.mall.api.wms.dto.LoadingItemDTO;
import com.mall.api.wms.dto.LoadingOrderDTO;
import com.mall.api.wms.dto.OutboundOrderDTO;
import com.mall.api.wms.dto.OutboundRecheckDTO;
import com.mall.api.wms.dto.PickItemDTO;
import com.mall.api.wms.dto.PickTaskDTO;
import com.mall.api.wms.dto.ReturnHandoverDTO;
import com.mall.api.wms.dto.WaveBatchDTO;
import com.mall.api.wms.dto.WmsOperationLogDTO;
import com.mall.api.wms.vo.WmsOutboundQueryVO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.DataScopeContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import com.mall.common.page.PageResult;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsDeliveryOrder;
import com.mall.wms.entity.WmsDeliveryStation;
import com.mall.wms.entity.WmsDriverSignRecord;
import com.mall.wms.entity.WmsLoadingItem;
import com.mall.wms.entity.WmsLoadingOrder;
import com.mall.wms.entity.WmsOperationLog;
import com.mall.wms.entity.WmsOutboundOrder;
import com.mall.wms.entity.WmsOutboundRecheck;
import com.mall.wms.entity.WmsPickItem;
import com.mall.wms.entity.WmsPickTask;
import com.mall.wms.entity.WmsReturnHandover;
import com.mall.wms.entity.WmsWaveBatch;
import com.mall.wms.mapper.WmsDeliveryOrderMapper;
import com.mall.wms.mapper.WmsDeliveryStationMapper;
import com.mall.wms.mapper.WmsDriverSignRecordMapper;
import com.mall.wms.mapper.WmsLoadingItemMapper;
import com.mall.wms.mapper.WmsLoadingOrderMapper;
import com.mall.wms.mapper.WmsOperationLogMapper;
import com.mall.wms.mapper.WmsOutboundOrderMapper;
import com.mall.wms.mapper.WmsOutboundRecheckMapper;
import com.mall.wms.mapper.WmsPickItemMapper;
import com.mall.wms.mapper.WmsPickTaskMapper;
import com.mall.wms.mapper.WmsReturnHandoverMapper;
import com.mall.wms.mapper.WmsWaveBatchMapper;
import com.mall.wms.service.WmsOutboundService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class WmsOutboundServiceImpl extends WmsReadSupport implements WmsOutboundService {

    private final WmsWaveBatchMapper waveBatchMapper;
    private final WmsPickTaskMapper pickTaskMapper;
    private final WmsPickItemMapper pickItemMapper;
    private final WmsLoadingOrderMapper loadingOrderMapper;
    private final WmsLoadingItemMapper loadingItemMapper;
    private final WmsOutboundOrderMapper outboundOrderMapper;
    private final WmsOutboundRecheckMapper outboundRecheckMapper;
    private final WmsDeliveryOrderMapper deliveryOrderMapper;
    private final WmsDeliveryStationMapper deliveryStationMapper;
    private final WmsDriverSignRecordMapper driverSignRecordMapper;
    private final WmsReturnHandoverMapper returnHandoverMapper;
    private final WmsOperationLogMapper operationLogMapper;
    private final WmsConvert wmsConvert;
    private final WmsSnapshotReadService snapshotReadService;
    private final OutboxPublisher outboxPublisher;

    public WmsOutboundServiceImpl(
            final WmsWaveBatchMapper waveBatchMapper,
            final WmsPickTaskMapper pickTaskMapper,
            final WmsPickItemMapper pickItemMapper,
            final WmsLoadingOrderMapper loadingOrderMapper,
            final WmsLoadingItemMapper loadingItemMapper,
            final WmsOutboundOrderMapper outboundOrderMapper,
            final WmsOutboundRecheckMapper outboundRecheckMapper,
            final WmsDeliveryOrderMapper deliveryOrderMapper,
            final WmsDeliveryStationMapper deliveryStationMapper,
            final WmsDriverSignRecordMapper driverSignRecordMapper,
            final WmsReturnHandoverMapper returnHandoverMapper,
            final WmsOperationLogMapper operationLogMapper,
            final WmsConvert wmsConvert,
            final WmsSnapshotReadService snapshotReadService,
            final OutboxPublisher outboxPublisher) {
        this.waveBatchMapper = waveBatchMapper;
        this.pickTaskMapper = pickTaskMapper;
        this.pickItemMapper = pickItemMapper;
        this.loadingOrderMapper = loadingOrderMapper;
        this.loadingItemMapper = loadingItemMapper;
        this.outboundOrderMapper = outboundOrderMapper;
        this.outboundRecheckMapper = outboundRecheckMapper;
        this.deliveryOrderMapper = deliveryOrderMapper;
        this.deliveryStationMapper = deliveryStationMapper;
        this.driverSignRecordMapper = driverSignRecordMapper;
        this.returnHandoverMapper = returnHandoverMapper;
        this.operationLogMapper = operationLogMapper;
        this.wmsConvert = wmsConvert;
        this.snapshotReadService = snapshotReadService;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    public PageResult<WaveBatchDTO> pageWaveBatches(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsWaveBatch> wrapper = new LambdaQueryWrapper<WmsWaveBatch>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsWaveBatch::getWaveNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWarehouseId() != null, WmsWaveBatch::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getLineId() != null, WmsWaveBatch::getLineId, safeQuery.getLineId())
                .eq(safeQuery.getDeliveryDate() != null, WmsWaveBatch::getDeliveryDate,
                        safeQuery.getDeliveryDate())
                .eq(safeQuery.getStatus() != null, WmsWaveBatch::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsWaveBatch::getId);
        return toPage(safeQuery, waveBatchMapper, wrapper, wmsConvert::toWaveBatchDTO);
    }

    @Override
    public WaveBatchDTO getWaveBatch(final Long id) {
        return getById(id, waveBatchMapper, wmsConvert::toWaveBatchDTO, "WaveBatch");
    }

    @Override
    public PageResult<PickTaskDTO> pagePickTasks(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsPickTask> wrapper = new LambdaQueryWrapper<WmsPickTask>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsPickTask::getPickNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWaveId() != null, WmsPickTask::getWaveId, safeQuery.getWaveId())
                .eq(safeQuery.getWarehouseId() != null, WmsPickTask::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getLineId() != null, WmsPickTask::getLineId, safeQuery.getLineId())
                .eq(safeQuery.getStatus() != null, WmsPickTask::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsPickTask::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.PICK_TASK,
                toPage(safeQuery, pickTaskMapper, wrapper, wmsConvert::toPickTaskDTO));
    }

    @Override
    public PickTaskDTO getPickTask(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.PICK_TASK,
                getById(id, pickTaskMapper, wmsConvert::toPickTaskDTO, "PickTask"));
    }

    @Override
    public PageResult<PickItemDTO> pagePickItems(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsPickItem> wrapper = new LambdaQueryWrapper<WmsPickItem>()
                .eq(safeQuery.getPickId() != null, WmsPickItem::getPickId, safeQuery.getPickId())
                .eq(safeQuery.getSkuId() != null, WmsPickItem::getSkuId, safeQuery.getSkuId())
                .orderByDesc(WmsPickItem::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.PICK_ITEM,
                toPage(safeQuery, pickItemMapper, wrapper, wmsConvert::toPickItemDTO));
    }

    @Override
    public PickItemDTO getPickItem(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.PICK_ITEM,
                getById(id, pickItemMapper, wmsConvert::toPickItemDTO, "PickItem"));
    }

    @Override
    public PageResult<LoadingOrderDTO> pageLoadingOrders(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsLoadingOrder> wrapper = new LambdaQueryWrapper<WmsLoadingOrder>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsLoadingOrder::getLoadingNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWaveId() != null, WmsLoadingOrder::getWaveId, safeQuery.getWaveId())
                .eq(safeQuery.getWarehouseId() != null, WmsLoadingOrder::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getLineId() != null, WmsLoadingOrder::getLineId, safeQuery.getLineId())
                .eq(safeQuery.getDriverAccountId() != null, WmsLoadingOrder::getDriverAccountId,
                        safeQuery.getDriverAccountId())
                .eq(safeQuery.getDeliveryDate() != null, WmsLoadingOrder::getDeliveryDate,
                        safeQuery.getDeliveryDate())
                .eq(safeQuery.getStatus() != null, WmsLoadingOrder::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsLoadingOrder::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.LOADING_ORDER,
                toPage(safeQuery, loadingOrderMapper, wrapper, wmsConvert::toLoadingOrderDTO));
    }

    @Override
    public LoadingOrderDTO getLoadingOrder(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.LOADING_ORDER,
                getById(id, loadingOrderMapper, wmsConvert::toLoadingOrderDTO, "LoadingOrder"));
    }

    @Override
    public PageResult<LoadingItemDTO> pageLoadingItems(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsLoadingItem> wrapper = new LambdaQueryWrapper<WmsLoadingItem>()
                .eq(safeQuery.getLoadingId() != null, WmsLoadingItem::getLoadingId, safeQuery.getLoadingId())
                .eq(safeQuery.getStationId() != null, WmsLoadingItem::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getSkuId() != null, WmsLoadingItem::getSkuId, safeQuery.getSkuId())
                .orderByDesc(WmsLoadingItem::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.LOADING_ITEM,
                toPage(safeQuery, loadingItemMapper, wrapper, wmsConvert::toLoadingItemDTO));
    }

    @Override
    public LoadingItemDTO getLoadingItem(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.LOADING_ITEM,
                getById(id, loadingItemMapper, wmsConvert::toLoadingItemDTO, "LoadingItem"));
    }

    @Override
    public PageResult<OutboundOrderDTO> pageOutboundOrders(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsOutboundOrder> wrapper = new LambdaQueryWrapper<WmsOutboundOrder>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsOutboundOrder::getOutboundNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getLoadingId() != null, WmsOutboundOrder::getLoadingId, safeQuery.getLoadingId())
                .eq(safeQuery.getWarehouseId() != null, WmsOutboundOrder::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getLineId() != null, WmsOutboundOrder::getLineId, safeQuery.getLineId())
                .eq(safeQuery.getStatus() != null, WmsOutboundOrder::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsOutboundOrder::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.OUTBOUND_ORDER,
                toPage(safeQuery, outboundOrderMapper, wrapper, wmsConvert::toOutboundOrderDTO));
    }

    @Override
    public OutboundOrderDTO getOutboundOrder(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.OUTBOUND_ORDER,
                getById(id, outboundOrderMapper, wmsConvert::toOutboundOrderDTO, "OutboundOrder"));
    }

    @Override
    public PageResult<OutboundRecheckDTO> pageOutboundRechecks(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsOutboundRecheck> wrapper = new LambdaQueryWrapper<WmsOutboundRecheck>()
                .eq(safeQuery.getOutboundId() != null, WmsOutboundRecheck::getOutboundId,
                        safeQuery.getOutboundId())
                .eq(safeQuery.getWarehouseId() != null, WmsOutboundRecheck::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getPickId() != null, WmsOutboundRecheck::getPickTaskId,
                        safeQuery.getPickId())
                .eq(safeQuery.getStatus() != null, WmsOutboundRecheck::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsOutboundRecheck::getId);
        return toPage(safeQuery, outboundRecheckMapper, wrapper, wmsConvert::toOutboundRecheckDTO);
    }

    @Override
    public OutboundRecheckDTO getOutboundRecheck(final Long id) {
        return getById(id, outboundRecheckMapper, wmsConvert::toOutboundRecheckDTO, "OutboundRecheck");
    }

    @Override
    @Transactional
    public PickTaskDTO completePick(final Long id, final WmsCommandVO command) {
        requireCommand(command);
        final WmsPickTask task = pickTaskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "拣货任务不存在");
        }
        if (task.getStatus() != null && task.getStatus() == 30L) {
            return wmsConvert.toPickTaskDTO(task);
        }
        if (task.getStatus() == null || (task.getStatus() != 10L && task.getStatus() != 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可完成拣货");
        }
        final long actualQty = command.getActualQty() == null ? zero(task.getRequiredQty()) : command.getActualQty();
        if (actualQty != zero(task.getRequiredQty())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "实拣数量必须等于应拣数量，差异请先走缺货处理");
        }
        final long before = zero(task.getStatus());
        task.setActualQty(actualQty);
        task.setShortageQty(0L);
        task.setStatus(30L);
        task.setCompleteTime(LocalDateTime.now());
        pickTaskMapper.updateById(task);
        createPendingRechecks(task);
        writeOperationLog(task.getWarehouseId(), command, "PICK_TASK", task.getPickNo(), before, 30L,
                "COMPLETE_PICK");
        return wmsConvert.toPickTaskDTO(task);
    }

    @Override
    @Transactional
    public OutboundRecheckDTO completeRecheck(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsOutboundRecheck recheck = outboundRecheckMapper.selectById(id);
        if (recheck == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "出库复检记录不存在");
        }
        final WmsOutboundRecheck existing = outboundRecheckMapper.selectOne(new LambdaQueryWrapper<WmsOutboundRecheck>()
                .eq(WmsOutboundRecheck::getIdempotentKey, command.getIdempotentKey()));
        if (existing != null) {
            if (!Objects.equals(existing.getId(), recheck.getId())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "幂等键已用于其他复检记录");
            }
            return wmsConvert.toOutboundRecheckDTO(existing);
        }
        if (Long.valueOf(30L).equals(recheck.getStatus()) || Long.valueOf(40L).equals(recheck.getStatus())) {
            return wmsConvert.toOutboundRecheckDTO(recheck);
        }
        if (!Long.valueOf(10L).equals(recheck.getStatus()) && !Long.valueOf(20L).equals(recheck.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可完成复检");
        }
        final long requiredQty = zero(recheck.getRequiredQty());
        final long checkedQty = command.getActualQty() == null ? requiredQty : command.getActualQty();
        final long before = zero(recheck.getStatus());
        recheck.setCheckedQty(checkedQty);
        recheck.setOperatorId(accountId);
        recheck.setIdempotentKey(command.getIdempotentKey());
        if (checkedQty == requiredQty) {
            recheck.setStatus(30L);
            recheck.setFailReason(null);
        } else {
            recheck.setStatus(40L);
            recheck.setFailReason("复检数量与应复检数量不一致");
        }
        outboundRecheckMapper.updateById(recheck);
        writeOperationLog(recheck.getWarehouseId(), command, "OUTBOUND_RECHECK", String.valueOf(recheck.getId()),
                before, recheck.getStatus(), "COMPLETE_RECHECK");
        return wmsConvert.toOutboundRecheckDTO(recheck);
    }

    @Override
    @Transactional
    public LoadingOrderDTO completeLoading(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsLoadingOrder loading = loadingOrderMapper.selectById(id);
        if (loading == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "装车单不存在");
        }
        if (loading.getStatus() != null && loading.getStatus() >= 20L) {
            return wmsConvert.toLoadingOrderDTO(loading);
        }
        if (!Long.valueOf(10L).equals(loading.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可装车");
        }
        final List<WmsPickTask> picks = pickTaskMapper.selectList(new LambdaQueryWrapper<WmsPickTask>()
                .eq(WmsPickTask::getWaveId, loading.getWaveId())
                .eq(WmsPickTask::getWarehouseId, loading.getWarehouseId()));
        if (picks.isEmpty() || picks.stream().anyMatch(pick -> !Long.valueOf(30L).equals(pick.getStatus()))) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "拣货未全部完成，不能装车");
        }
        final WmsOutboundOrder outbound = outboundOrderMapper.selectOne(new LambdaQueryWrapper<WmsOutboundOrder>()
                .eq(WmsOutboundOrder::getLoadingId, loading.getId()));
        if (outbound == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "装车单未绑定出库单，不能装车");
        }
        final List<WmsOutboundRecheck> rechecks = outboundRecheckMapper.selectList(
                new LambdaQueryWrapper<WmsOutboundRecheck>().eq(WmsOutboundRecheck::getOutboundId, outbound.getId()));
        if (rechecks.isEmpty() || rechecks.stream().anyMatch(recheck -> !Long.valueOf(30L).equals(recheck.getStatus()))) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "出库复检未全部完成，不能装车");
        }
        final long actualQty = command.getActualQty() == null ? zero(loading.getRequiredQty()) : command.getActualQty();
        if (actualQty != zero(loading.getRequiredQty())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "实装数量必须等于应装数量，差异请先走异常处理");
        }
        final long before = zero(loading.getStatus());
        loading.setActualQty(actualQty);
        loading.setStatus(20L);
        loading.setLoadAccountId(accountId);
        loading.setLoadTime(LocalDateTime.now());
        loadingOrderMapper.updateById(loading);
        writeOperationLog(loading.getWarehouseId(), command, "LOADING_ORDER", loading.getLoadingNo(), before, 20L,
                "COMPLETE_LOADING");
        return wmsConvert.toLoadingOrderDTO(loading);
    }

    @Override
    @Transactional
    public OutboundOrderDTO confirmOutbound(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsOutboundOrder outbound = outboundOrderMapper.selectById(id);
        if (outbound == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "出库单不存在");
        }
        if (Long.valueOf(20L).equals(outbound.getStatus())) {
            return wmsConvert.toOutboundOrderDTO(outbound);
        }
        if (!Long.valueOf(10L).equals(outbound.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可确认出库");
        }
        final WmsLoadingOrder loading = loadingOrderMapper.selectById(outbound.getLoadingId());
        if (loading == null || !Long.valueOf(20L).equals(loading.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "未完成装车，不能确认出库");
        }
        final long before = zero(outbound.getStatus());
        final LocalDateTime now = LocalDateTime.now();
        outbound.setStatus(20L);
        outbound.setOutboundAccountId(accountId);
        outbound.setOutboundTime(now);
        outbound.setIdempotentKey(command.getIdempotentKey());
        outboundOrderMapper.updateById(outbound);
        loading.setStatus(30L);
        loading.setOutboundAccountId(accountId);
        loading.setOutboundTime(now);
        loadingOrderMapper.updateById(loading);
        writeOperationLog(outbound.getWarehouseId(), command, "OUTBOUND_ORDER", outbound.getOutboundNo(), before, 20L,
                "CONFIRM_OUTBOUND");
        outboxPublisher.enqueue(new EventEnvelope(
                "OUTBOUND_COMPLETED-" + outbound.getId(), command.getIdempotentKey(),
                outbound.getOutboundNo(), "OUTBOUND_COMPLETED", 1, now,
                Map.of("outboundId", outbound.getId(), "outboundNo", outbound.getOutboundNo(),
                        "warehouseId", outbound.getWarehouseId(), "outboundQty", outbound.getOutboundQty())));
        return wmsConvert.toOutboundOrderDTO(outbound);
    }

    @Override
    @Transactional
    public DeliveryOrderDTO startDelivery(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsDeliveryOrder delivery = deliveryOrderMapper.selectById(id);
        if (delivery == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "配送单不存在");
        }
        if (!Objects.equals(delivery.getDriverAccountId(), accountId)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "司机无权操作该配送单");
        }
        if (Long.valueOf(20L).equals(delivery.getStatus())) {
            return wmsConvert.toDeliveryOrderDTO(delivery);
        }
        if (!Long.valueOf(10L).equals(delivery.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可发车");
        }
        final WmsOutboundOrder outbound = outboundOrderMapper.selectById(delivery.getOutboundId());
        if (outbound == null || !Long.valueOf(20L).equals(outbound.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "出库未完成，不能发车");
        }
        final long before = zero(delivery.getStatus());
        delivery.setStatus(20L);
        delivery.setStartTime(LocalDateTime.now());
        deliveryOrderMapper.updateById(delivery);
        writeOperationLog(delivery.getWarehouseId(), command, "DELIVERY_ORDER", delivery.getDeliveryNo(), before,
                20L, "START_DELIVERY");
        return wmsConvert.toDeliveryOrderDTO(delivery);
    }

    @Override
    @Transactional
    public DeliveryStationDTO arriveStation(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsDeliveryStation station = deliveryStationMapper.selectById(id);
        if (station == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "配送自提点不存在");
        }
        final WmsDeliveryOrder delivery = deliveryOrderMapper.selectById(station.getDeliveryId());
        if (delivery == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "配送单不存在");
        }
        if (!Objects.equals(delivery.getDriverAccountId(), accountId)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "司机无权操作该配送线路");
        }
        if (Long.valueOf(20L).equals(station.getStatus()) || Long.valueOf(30L).equals(station.getStatus())) {
            return wmsConvert.toDeliveryStationDTO(station);
        }
        if (!Long.valueOf(10L).equals(station.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可签到");
        }
        if (!Long.valueOf(20L).equals(delivery.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "配送单未发车，不能到站签到");
        }
        final WmsDriverSignRecord existing = driverSignRecordMapper.selectOne(new LambdaQueryWrapper<WmsDriverSignRecord>()
                .eq(WmsDriverSignRecord::getSignNo, command.getIdempotentKey()));
        if (existing != null) {
            if (!Objects.equals(existing.getDeliveryId(), station.getDeliveryId())
                    || !Objects.equals(existing.getStationId(), station.getStationId())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "幂等键已用于其他签到");
            }
            return wmsConvert.toDeliveryStationDTO(station);
        }
        final LocalDateTime now = LocalDateTime.now();
        final long before = zero(station.getStatus());
        station.setStatus(20L);
        station.setArriveTime(now);
        deliveryStationMapper.updateById(station);
        final WmsDriverSignRecord sign = new WmsDriverSignRecord();
        sign.setId(IdWorker.getId());
        sign.setSignNo(command.getIdempotentKey());
        sign.setDeliveryId(station.getDeliveryId());
        sign.setStationId(station.getStationId());
        sign.setDriverAccountId(accountId);
        sign.setSignType(1L);
        sign.setRemark("司机到站签到");
        driverSignRecordMapper.insert(sign);
        writeOperationLog(delivery.getWarehouseId(), command, "DELIVERY_STATION", String.valueOf(station.getId()),
                before, 20L, "ARRIVE_STATION");
        return wmsConvert.toDeliveryStationDTO(station);
    }

    @Override
    @Transactional
    public ReturnHandoverDTO confirmReturnHandover(final Long id, final WmsCommandVO command) {
        final Long accountId = requireCommand(command);
        final WmsReturnHandover handover = returnHandoverMapper.selectById(id);
        if (handover == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "回仓交接单不存在");
        }
        if (!Objects.equals(handover.getDriverAccountId(), accountId)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "司机无权操作该回仓交接单");
        }
        if (Long.valueOf(20L).equals(handover.getStatus()) || Long.valueOf(30L).equals(handover.getStatus())) {
            return wmsConvert.toReturnHandoverDTO(handover);
        }
        if (!Long.valueOf(10L).equals(handover.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前状态不可确认回仓");
        }
        final WmsDeliveryOrder delivery = deliveryOrderMapper.selectById(handover.getDeliveryId());
        if (delivery == null || delivery.getStatus() == null || delivery.getStatus() < 20L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "配送尚未发车，不能回仓交接");
        }
        final WmsDeliveryStation station = deliveryStationMapper.selectOne(new LambdaQueryWrapper<WmsDeliveryStation>()
                .eq(WmsDeliveryStation::getDeliveryId, handover.getDeliveryId())
                .eq(WmsDeliveryStation::getStationId, handover.getStationId()));
        if (station == null || station.getStatus() == null || station.getStatus() < 20L) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "自提点尚未到站，不能回仓交接");
        }
        final long before = zero(handover.getStatus());
        handover.setStatus(20L);
        handover.setSupervisorAccountId(accountId);
        handover.setConfirmTime(LocalDateTime.now());
        handover.setRemark("司机回仓交接确认");
        returnHandoverMapper.updateById(handover);
        writeOperationLog(handover.getWarehouseId(), command, "RETURN_HANDOVER", handover.getReturnNo(), before,
                20L, "CONFIRM_RETURN_HANDOVER");
        return wmsConvert.toReturnHandoverDTO(handover);
    }

    private Long requireCommand(final WmsCommandVO command) {
        if (command == null || !StringUtils.hasText(command.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "幂等键不能为空");
        }
        final Long authenticatedAccountId = DataScopeContext.get() == null ? null : DataScopeContext.get().getAccountId();
        if (authenticatedAccountId == null) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "未获取到认证操作账号");
        }
        return authenticatedAccountId;
    }

    private void createPendingRechecks(final WmsPickTask task) {
        final List<WmsLoadingOrder> loadings = loadingOrderMapper.selectList(new LambdaQueryWrapper<WmsLoadingOrder>()
                .eq(WmsLoadingOrder::getWaveId, task.getWaveId())
                .eq(WmsLoadingOrder::getWarehouseId, task.getWarehouseId())
                .eq(task.getLineId() != null, WmsLoadingOrder::getLineId, task.getLineId()));
        for (WmsLoadingOrder loading : loadings) {
            final WmsOutboundOrder outbound = outboundOrderMapper.selectOne(new LambdaQueryWrapper<WmsOutboundOrder>()
                    .eq(WmsOutboundOrder::getLoadingId, loading.getId()));
            if (outbound == null) {
                continue;
            }
            final WmsOutboundRecheck existing = outboundRecheckMapper.selectOne(
                    new LambdaQueryWrapper<WmsOutboundRecheck>()
                            .eq(WmsOutboundRecheck::getOutboundId, outbound.getId())
                            .eq(WmsOutboundRecheck::getPickTaskId, task.getId()));
            if (existing != null) {
                continue;
            }
            final WmsOutboundRecheck recheck = new WmsOutboundRecheck();
            recheck.setId(IdWorker.getId());
            recheck.setOutboundId(outbound.getId());
            recheck.setPickTaskId(task.getId());
            recheck.setWarehouseId(task.getWarehouseId());
            recheck.setRequiredQty(task.getActualQty() == null ? zero(task.getRequiredQty()) : task.getActualQty());
            recheck.setCheckedQty(0L);
            recheck.setStatus(10L);
            outboundRecheckMapper.insert(recheck);
        }
    }

    private void writeOperationLog(final Long warehouseId, final WmsCommandVO command, final String bizType,
            final String bizNo, final long before, final long after, final String action) {
        final WmsOperationLog log = new WmsOperationLog();
        log.setId(IdWorker.getId());
        log.setLogNo("WMS" + IdWorker.getIdStr());
        log.setWarehouseId(warehouseId);
        log.setAccountId(requireCommand(command));
        log.setRoleCode("warehouse");
        log.setModuleCode("wms");
        log.setActionCode(action);
        log.setBizType(bizType);
        log.setBizNo(bizNo);
        log.setBeforeStatus(before);
        log.setAfterStatus(after);
        log.setReason("幂等键:" + command.getIdempotentKey());
        log.setResultStatus(1L);
        operationLogMapper.insert(log);
    }

    private long zero(final Long value) { return value == null ? 0L : value; }

    @Override
    public PageResult<DeliveryOrderDTO> pageDeliveryOrders(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsDeliveryOrder> wrapper = new LambdaQueryWrapper<WmsDeliveryOrder>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsDeliveryOrder::getDeliveryNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getOutboundId() != null, WmsDeliveryOrder::getOutboundId, safeQuery.getOutboundId())
                .eq(safeQuery.getLoadingId() != null, WmsDeliveryOrder::getLoadingId, safeQuery.getLoadingId())
                .eq(safeQuery.getWarehouseId() != null, WmsDeliveryOrder::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getLineId() != null, WmsDeliveryOrder::getLineId, safeQuery.getLineId())
                .eq(safeQuery.getDriverAccountId() != null, WmsDeliveryOrder::getDriverAccountId,
                        safeQuery.getDriverAccountId())
                .eq(safeQuery.getDeliveryDate() != null, WmsDeliveryOrder::getDeliveryDate,
                        safeQuery.getDeliveryDate())
                .eq(safeQuery.getStatus() != null, WmsDeliveryOrder::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsDeliveryOrder::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.DELIVERY_ORDER,
                toPage(safeQuery, deliveryOrderMapper, wrapper, wmsConvert::toDeliveryOrderDTO));
    }

    @Override
    public DeliveryOrderDTO getDeliveryOrder(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.DELIVERY_ORDER,
                getById(id, deliveryOrderMapper, wmsConvert::toDeliveryOrderDTO, "DeliveryOrder"));
    }

    @Override
    public PageResult<DeliveryStationDTO> pageDeliveryStations(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsDeliveryStation> wrapper = new LambdaQueryWrapper<WmsDeliveryStation>()
                .eq(safeQuery.getDeliveryId() != null, WmsDeliveryStation::getDeliveryId,
                        safeQuery.getDeliveryId())
                .eq(safeQuery.getStationId() != null, WmsDeliveryStation::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getStatus() != null, WmsDeliveryStation::getStatus, safeQuery.getStatus())
                .orderByAsc(WmsDeliveryStation::getDeliverySort)
                .orderByDesc(WmsDeliveryStation::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.DELIVERY_STATION,
                toPage(safeQuery, deliveryStationMapper, wrapper, wmsConvert::toDeliveryStationDTO));
    }

    @Override
    public DeliveryStationDTO getDeliveryStation(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.DELIVERY_STATION,
                getById(id, deliveryStationMapper, wmsConvert::toDeliveryStationDTO, "DeliveryStation"));
    }

    @Override
    public PageResult<DriverSignRecordDTO> pageDriverSignRecords(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsDriverSignRecord> wrapper = new LambdaQueryWrapper<WmsDriverSignRecord>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsDriverSignRecord::getSignNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getDeliveryId() != null, WmsDriverSignRecord::getDeliveryId,
                        safeQuery.getDeliveryId())
                .eq(safeQuery.getStationId() != null, WmsDriverSignRecord::getStationId,
                        safeQuery.getStationId())
                .eq(safeQuery.getDriverAccountId() != null, WmsDriverSignRecord::getDriverAccountId,
                        safeQuery.getDriverAccountId())
                .eq(safeQuery.getSignType() != null, WmsDriverSignRecord::getSignType, safeQuery.getSignType())
                .orderByDesc(WmsDriverSignRecord::getId);
        return toPage(safeQuery, driverSignRecordMapper, wrapper, wmsConvert::toDriverSignRecordDTO);
    }

    @Override
    public DriverSignRecordDTO getDriverSignRecord(final Long id) {
        return getById(id, driverSignRecordMapper, wmsConvert::toDriverSignRecordDTO, "DriverSignRecord");
    }

    @Override
    public PageResult<ReturnHandoverDTO> pageReturnHandovers(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsReturnHandover> wrapper = new LambdaQueryWrapper<WmsReturnHandover>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsReturnHandover::getReturnNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getDeliveryId() != null, WmsReturnHandover::getDeliveryId,
                        safeQuery.getDeliveryId())
                .eq(safeQuery.getStationId() != null, WmsReturnHandover::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getSkuId() != null, WmsReturnHandover::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getWarehouseId() != null, WmsReturnHandover::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getDriverAccountId() != null, WmsReturnHandover::getDriverAccountId,
                        safeQuery.getDriverAccountId())
                .eq(safeQuery.getReasonType() != null, WmsReturnHandover::getReasonType,
                        safeQuery.getReasonType())
                .eq(safeQuery.getStatus() != null, WmsReturnHandover::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsReturnHandover::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.RETURN_HANDOVER,
                toPage(safeQuery, returnHandoverMapper, wrapper, wmsConvert::toReturnHandoverDTO));
    }

    @Override
    public ReturnHandoverDTO getReturnHandover(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.RETURN_HANDOVER,
                getById(id, returnHandoverMapper, wmsConvert::toReturnHandoverDTO, "ReturnHandover"));
    }

    @Override
    public PageResult<WmsOperationLogDTO> pageOperationLogs(final WmsOutboundQueryVO query) {
        final WmsOutboundQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsOperationLog> wrapper = new LambdaQueryWrapper<WmsOperationLog>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(WmsOperationLog::getLogNo, safeQuery.getKeyword())
                        .or()
                        .like(WmsOperationLog::getBizNo, safeQuery.getKeyword()))
                .eq(safeQuery.getWarehouseId() != null, WmsOperationLog::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getAccountId() != null, WmsOperationLog::getAccountId, safeQuery.getAccountId())
                .eq(StringUtils.hasText(safeQuery.getModuleCode()), WmsOperationLog::getModuleCode,
                        safeQuery.getModuleCode())
                .eq(StringUtils.hasText(safeQuery.getActionCode()), WmsOperationLog::getActionCode,
                        safeQuery.getActionCode())
                .eq(StringUtils.hasText(safeQuery.getBizType()), WmsOperationLog::getBizType, safeQuery.getBizType())
                .eq(StringUtils.hasText(safeQuery.getBizNo()), WmsOperationLog::getBizNo, safeQuery.getBizNo())
                .eq(safeQuery.getResultStatus() != null, WmsOperationLog::getResultStatus,
                        safeQuery.getResultStatus())
                .orderByDesc(WmsOperationLog::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.OPERATION_LOG,
                toPage(safeQuery, operationLogMapper, wrapper, wmsConvert::toWmsOperationLogDTO));
    }

    @Override
    public WmsOperationLogDTO getOperationLog(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.OPERATION_LOG,
                getById(id, operationLogMapper, wmsConvert::toWmsOperationLogDTO, "WmsOperationLog"));
    }

    private WmsOutboundQueryVO safeQuery(final WmsOutboundQueryVO query) {
        return query == null ? new WmsOutboundQueryVO() : query;
    }
}
