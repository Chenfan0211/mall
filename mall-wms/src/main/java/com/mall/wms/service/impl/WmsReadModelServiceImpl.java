package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.api.wms.dto.WmsDeliveryRouteDTO;
import com.mall.api.wms.dto.WmsOutboundTrendDTO;
import com.mall.api.wms.dto.WmsTaskDetailDTO;
import com.mall.api.wms.dto.WmsTaskItemDTO;
import com.mall.api.wms.dto.WmsTodoDTO;
import com.mall.api.wms.dto.WmsWorkbenchDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsDeliveryOrder;
import com.mall.wms.entity.WmsDeliveryStation;
import com.mall.wms.entity.WmsDriver;
import com.mall.wms.entity.WmsInboundItem;
import com.mall.wms.entity.WmsInboundOrder;
import com.mall.wms.entity.WmsInventory;
import com.mall.wms.entity.WmsLine;
import com.mall.wms.entity.WmsLoadingItem;
import com.mall.wms.entity.WmsLoadingOrder;
import com.mall.wms.entity.WmsOutboundOrder;
import com.mall.wms.entity.WmsPickItem;
import com.mall.wms.entity.WmsPickTask;
import com.mall.wms.entity.WmsPutawayTask;
import com.mall.wms.entity.WmsReturnHandover;
import com.mall.wms.entity.WmsWarehouse;
import com.mall.wms.mapper.WmsDeliveryOrderMapper;
import com.mall.wms.mapper.WmsDeliveryStationMapper;
import com.mall.wms.mapper.WmsDriverMapper;
import com.mall.wms.mapper.WmsInboundItemMapper;
import com.mall.wms.mapper.WmsInboundOrderMapper;
import com.mall.wms.mapper.WmsInventoryMapper;
import com.mall.wms.mapper.WmsLineMapper;
import com.mall.wms.mapper.WmsLoadingItemMapper;
import com.mall.wms.mapper.WmsLoadingOrderMapper;
import com.mall.wms.mapper.WmsOutboundOrderMapper;
import com.mall.wms.mapper.WmsPickItemMapper;
import com.mall.wms.mapper.WmsPickTaskMapper;
import com.mall.wms.mapper.WmsPutawayTaskMapper;
import com.mall.wms.mapper.WmsReturnHandoverMapper;
import com.mall.wms.mapper.WmsWarehouseMapper;
import com.mall.wms.service.WmsReadModelService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WmsReadModelServiceImpl implements WmsReadModelService {

    private static final int TODO_LIMIT = 10;
    private static final int TREND_DAYS = 7;

    private final WmsInboundOrderMapper inboundOrderMapper;
    private final WmsInboundItemMapper inboundItemMapper;
    private final WmsPutawayTaskMapper putawayTaskMapper;
    private final WmsInventoryMapper inventoryMapper;
    private final WmsPickTaskMapper pickTaskMapper;
    private final WmsPickItemMapper pickItemMapper;
    private final WmsLoadingOrderMapper loadingOrderMapper;
    private final WmsLoadingItemMapper loadingItemMapper;
    private final WmsOutboundOrderMapper outboundOrderMapper;
    private final WmsDeliveryOrderMapper deliveryOrderMapper;
    private final WmsDeliveryStationMapper deliveryStationMapper;
    private final WmsReturnHandoverMapper returnHandoverMapper;
    private final WmsWarehouseMapper warehouseMapper;
    private final WmsLineMapper lineMapper;
    private final WmsDriverMapper driverMapper;
    private final WmsConvert wmsConvert;
    private final WmsSnapshotReadService snapshotReadService;

    public WmsReadModelServiceImpl(
            final WmsInboundOrderMapper inboundOrderMapper,
            final WmsInboundItemMapper inboundItemMapper,
            final WmsPutawayTaskMapper putawayTaskMapper,
            final WmsInventoryMapper inventoryMapper,
            final WmsPickTaskMapper pickTaskMapper,
            final WmsPickItemMapper pickItemMapper,
            final WmsLoadingOrderMapper loadingOrderMapper,
            final WmsLoadingItemMapper loadingItemMapper,
            final WmsOutboundOrderMapper outboundOrderMapper,
            final WmsDeliveryOrderMapper deliveryOrderMapper,
            final WmsDeliveryStationMapper deliveryStationMapper,
            final WmsReturnHandoverMapper returnHandoverMapper,
            final WmsWarehouseMapper warehouseMapper,
            final WmsLineMapper lineMapper,
            final WmsDriverMapper driverMapper,
            final WmsConvert wmsConvert,
            final WmsSnapshotReadService snapshotReadService) {
        this.inboundOrderMapper = inboundOrderMapper;
        this.inboundItemMapper = inboundItemMapper;
        this.putawayTaskMapper = putawayTaskMapper;
        this.inventoryMapper = inventoryMapper;
        this.pickTaskMapper = pickTaskMapper;
        this.pickItemMapper = pickItemMapper;
        this.loadingOrderMapper = loadingOrderMapper;
        this.loadingItemMapper = loadingItemMapper;
        this.outboundOrderMapper = outboundOrderMapper;
        this.deliveryOrderMapper = deliveryOrderMapper;
        this.deliveryStationMapper = deliveryStationMapper;
        this.returnHandoverMapper = returnHandoverMapper;
        this.warehouseMapper = warehouseMapper;
        this.lineMapper = lineMapper;
        this.driverMapper = driverMapper;
        this.wmsConvert = wmsConvert;
        this.snapshotReadService = snapshotReadService;
    }

    @Override
    public WmsWorkbenchDTO getWorkbench(final Long warehouseId) {
        final WmsWorkbenchDTO dto = new WmsWorkbenchDTO();
        dto.setPendingInbound(inboundOrderMapper.selectCount(new LambdaQueryWrapper<WmsInboundOrder>()
                .eq(warehouseId != null, WmsInboundOrder::getWarehouseId, warehouseId)
                .lt(WmsInboundOrder::getStatus, 40L)));
        dto.setPendingPutaway(putawayTaskMapper.selectCount(new LambdaQueryWrapper<WmsPutawayTask>()
                .eq(warehouseId != null, WmsPutawayTask::getWarehouseId, warehouseId)
                .lt(WmsPutawayTask::getStatus, 30L)));
        dto.setPendingPick(pickTaskMapper.selectCount(new LambdaQueryWrapper<WmsPickTask>()
                .eq(warehouseId != null, WmsPickTask::getWarehouseId, warehouseId)
                .in(WmsPickTask::getStatus, 10L, 20L, 40L)));
        dto.setPendingLoading(loadingOrderMapper.selectCount(new LambdaQueryWrapper<WmsLoadingOrder>()
                .eq(warehouseId != null, WmsLoadingOrder::getWarehouseId, warehouseId)
                .lt(WmsLoadingOrder::getStatus, 30L)));
        dto.setPendingReturn(returnHandoverMapper.selectCount(new LambdaQueryWrapper<WmsReturnHandover>()
                .eq(warehouseId != null, WmsReturnHandover::getWarehouseId, warehouseId)
                .in(WmsReturnHandover::getStatus, 10L, 30L)));
        dto.setFrozenInventory(inventoryMapper.selectCount(new LambdaQueryWrapper<WmsInventory>()
                .eq(warehouseId != null, WmsInventory::getWarehouseId, warehouseId)
                .gt(WmsInventory::getFrozenQty, 0L)));
        dto.setCompletedToday(outboundOrderMapper.selectCount(new LambdaQueryWrapper<WmsOutboundOrder>()
                .eq(warehouseId != null, WmsOutboundOrder::getWarehouseId, warehouseId)
                .eq(WmsOutboundOrder::getStatus, 20L)
                .ge(WmsOutboundOrder::getOutboundTime, LocalDate.now().atStartOfDay())));
        dto.setTodos(loadTodos(warehouseId));
        dto.setOutboundTrend(loadTrend(warehouseId));
        return dto;
    }

    @Override
    public WmsTaskDetailDTO getTaskDetail(final String taskType, final Long taskId) {
        if (taskType == null || taskId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "taskType and taskId are required");
        }
        return switch (taskType.toUpperCase(Locale.ROOT)) {
            case "INBOUND" -> inboundDetail(taskId);
            case "PUTAWAY" -> putawayDetail(taskId);
            case "PICK" -> pickDetail(taskId);
            case "LOADING" -> loadingDetail(taskId);
            default -> throw new BusinessException(CommonErrorCode.PARAM_ERROR, "unsupported WMS task type");
        };
    }

    @Override
    public WmsDeliveryRouteDTO getDeliveryRoute(final Long deliveryId) {
        final WmsDeliveryOrder delivery = required(deliveryOrderMapper.selectById(deliveryId), "DeliveryOrder");
        final WmsDeliveryRouteDTO dto = new WmsDeliveryRouteDTO();
        dto.setDeliveryId(delivery.getId());
        dto.setDeliveryNo(delivery.getDeliveryNo());
        dto.setStatus(delivery.getStatus());
        dto.setDeliveryDate(delivery.getDeliveryDate());
        dto.setWarehouseName(warehouseName(delivery.getWarehouseId()));
        dto.setLineName(lineName(delivery.getLineId()));
        final WmsDriver driver = driverMapper.selectOne(new LambdaQueryWrapper<WmsDriver>()
                .eq(WmsDriver::getAccountId, delivery.getDriverAccountId()).last("LIMIT 1"));
        if (driver != null) {
            dto.setDriverName(driver.getDriverName());
            dto.setDriverMobile(driver.getDriverMobile());
            dto.setVehicleNo(driver.getVehicleNo());
        }
        final WmsLoadingOrder loading = loadingOrderMapper.selectById(delivery.getLoadingId());
        dto.setCargoCount(loading == null ? 0L : loading.getActualQty());
        final List<com.mall.api.wms.dto.LoadingItemDTO> loadingItems = loadingItemMapper.selectList(
                        new LambdaQueryWrapper<WmsLoadingItem>()
                                .eq(WmsLoadingItem::getLoadingId, delivery.getLoadingId()))
                .stream().map(wmsConvert::toLoadingItemDTO).toList();
        snapshotReadService.attach(WmsSnapshotReadService.LOADING_ITEM, loadingItems);
        dto.setItems(loadingItems.stream().map(item -> taskItem(item.getId(), item.getSkuId(), item.getStationId(),
                item.getRequiredQty(), item.getActualQty(), 0L, null, item.getSnapshot())).toList());
        final List<DeliveryStationDTO> stations = deliveryStationMapper.selectList(
                        new LambdaQueryWrapper<WmsDeliveryStation>()
                                .eq(WmsDeliveryStation::getDeliveryId, deliveryId)
                                .orderByAsc(WmsDeliveryStation::getDeliverySort))
                .stream().map(wmsConvert::toDeliveryStationDTO).toList();
        snapshotReadService.attach(WmsSnapshotReadService.DELIVERY_STATION, stations);
        dto.setStations(stations);
        return dto;
    }

    private WmsTaskDetailDTO inboundDetail(final Long taskId) {
        final WmsInboundOrder order = required(inboundOrderMapper.selectById(taskId), "InboundOrder");
        final List<com.mall.api.wms.dto.InboundItemDTO> items = inboundItemMapper.selectList(
                        new LambdaQueryWrapper<WmsInboundItem>().eq(WmsInboundItem::getInboundId, taskId))
                .stream().map(wmsConvert::toInboundItemDTO).toList();
        snapshotReadService.attach(WmsSnapshotReadService.INBOUND_ITEM, items);
        final WmsTaskDetailDTO dto = baseDetail("INBOUND", order.getId(), order.getInboundNo(), order.getWarehouseId(),
                null, order.getStatus(), order.getCreateTime(), order.getReceiveTime());
        dto.setSourceNo(order.getSourceNo());
        dto.setPlannedQty(sum(items.stream().map(com.mall.api.wms.dto.InboundItemDTO::getExpectedQty).toList()));
        dto.setActualQty(sum(items.stream().map(com.mall.api.wms.dto.InboundItemDTO::getReceivedQty).toList()));
        dto.setItems(items.stream().map(item -> taskItem(item.getId(), item.getSkuId(), null,
                item.getExpectedQty(), item.getReceivedQty(), item.getRejectedQty(), item.getBatchNo(), item.getSnapshot())).toList());
        return dto;
    }

    private WmsTaskDetailDTO pickDetail(final Long taskId) {
        final WmsPickTask task = required(pickTaskMapper.selectById(taskId), "PickTask");
        final List<com.mall.api.wms.dto.PickItemDTO> items = pickItemMapper.selectList(
                        new LambdaQueryWrapper<WmsPickItem>().eq(WmsPickItem::getPickId, taskId))
                .stream().map(wmsConvert::toPickItemDTO).toList();
        snapshotReadService.attach(WmsSnapshotReadService.PICK_ITEM, items);
        final WmsTaskDetailDTO dto = baseDetail("PICK", task.getId(), task.getPickNo(), task.getWarehouseId(),
                task.getLineId(), task.getStatus(), task.getCreateTime(), task.getCompleteTime());
        dto.setPlannedQty(task.getRequiredQty());
        dto.setActualQty(task.getActualQty());
        dto.setShortageQty(task.getShortageQty());
        dto.setItems(items.stream().map(item -> taskItem(item.getId(), item.getSkuId(), null,
                item.getRequiredQty(), item.getActualQty(), item.getShortageQty(), null, item.getSnapshot())).toList());
        return dto;
    }

    private WmsTaskDetailDTO putawayDetail(final Long taskId) {
        final WmsPutawayTask task = required(putawayTaskMapper.selectById(taskId), "PutawayTask");
        final com.mall.api.wms.dto.PutawayTaskDTO taskDto = wmsConvert.toPutawayTaskDTO(task);
        snapshotReadService.attach(WmsSnapshotReadService.PUTAWAY_TASK, taskDto);
        final WmsTaskDetailDTO dto = baseDetail("PUTAWAY", task.getId(), task.getPutawayNo(),
                task.getWarehouseId(), null, task.getStatus(), task.getCreateTime(), task.getCompleteTime());
        dto.setSourceNo(String.valueOf(task.getInboundId()));
        dto.setPlannedQty(task.getPutawayQty());
        dto.setActualQty(task.getActualQty());
        dto.setItems(List.of(taskItem(task.getId(), task.getSkuId(), null, task.getPutawayQty(),
                task.getActualQty(), 0L, null, taskDto.getSnapshot())));
        return dto;
    }

    private WmsTaskDetailDTO loadingDetail(final Long taskId) {
        final WmsLoadingOrder order = required(loadingOrderMapper.selectById(taskId), "LoadingOrder");
        final List<com.mall.api.wms.dto.LoadingItemDTO> items = loadingItemMapper.selectList(
                        new LambdaQueryWrapper<WmsLoadingItem>().eq(WmsLoadingItem::getLoadingId, taskId))
                .stream().map(wmsConvert::toLoadingItemDTO).toList();
        snapshotReadService.attach(WmsSnapshotReadService.LOADING_ITEM, items);
        final WmsTaskDetailDTO dto = baseDetail("LOADING", order.getId(), order.getLoadingNo(), order.getWarehouseId(),
                order.getLineId(), order.getStatus(), order.getCreateTime(), order.getOutboundTime());
        dto.setPlannedQty(order.getRequiredQty());
        dto.setActualQty(order.getActualQty());
        final WmsDriver driver = driverMapper.selectOne(new LambdaQueryWrapper<WmsDriver>()
                .eq(WmsDriver::getAccountId, order.getDriverAccountId()).last("LIMIT 1"));
        dto.setDriverName(driver == null ? null : driver.getDriverName());
        dto.setItems(items.stream().map(item -> taskItem(item.getId(), item.getSkuId(), item.getStationId(),
                item.getRequiredQty(), item.getActualQty(), 0L, null, item.getSnapshot())).toList());
        return dto;
    }

    private WmsTaskDetailDTO baseDetail(
            final String type, final Long id, final String bizNo, final Long warehouseId, final Long lineId,
            final Long status, final LocalDateTime createTime, final LocalDateTime completeTime) {
        final WmsTaskDetailDTO dto = new WmsTaskDetailDTO();
        dto.setTaskType(type);
        dto.setTaskId(id);
        dto.setBizNo(bizNo);
        dto.setWarehouseId(warehouseId);
        dto.setWarehouseName(warehouseName(warehouseId));
        dto.setLineId(lineId);
        dto.setLineName(lineName(lineId));
        dto.setStatus(status);
        dto.setCreateTime(createTime);
        dto.setCompleteTime(completeTime);
        return dto;
    }

    private List<WmsTodoDTO> loadTodos(final Long warehouseId) {
        final List<WmsTodoDTO> todos = new ArrayList<>();
        inboundOrderMapper.selectList(new LambdaQueryWrapper<WmsInboundOrder>()
                        .eq(warehouseId != null, WmsInboundOrder::getWarehouseId, warehouseId)
                        .lt(WmsInboundOrder::getStatus, 40L).orderByAsc(WmsInboundOrder::getCreateTime).last("LIMIT 5"))
                .forEach(row -> todos.add(todo("INBOUND", row.getId(), row.getInboundNo(), row.getStatus(),
                        "入库收货", row.getCreateTime())));
        putawayTaskMapper.selectList(new LambdaQueryWrapper<WmsPutawayTask>()
                        .eq(warehouseId != null, WmsPutawayTask::getWarehouseId, warehouseId)
                        .lt(WmsPutawayTask::getStatus, 30L).orderByAsc(WmsPutawayTask::getCreateTime).last("LIMIT 5"))
                .forEach(row -> todos.add(todo("PUTAWAY", row.getId(), row.getPutawayNo(), row.getStatus(),
                        "上架任务", row.getCreateTime())));
        pickTaskMapper.selectList(new LambdaQueryWrapper<WmsPickTask>()
                        .eq(warehouseId != null, WmsPickTask::getWarehouseId, warehouseId)
                        .in(WmsPickTask::getStatus, 10L, 20L, 40L).orderByAsc(WmsPickTask::getCreateTime).last("LIMIT 5"))
                .forEach(row -> todos.add(todo("PICK", row.getId(), row.getPickNo(), row.getStatus(),
                        "拣货任务", row.getCreateTime())));
        loadingOrderMapper.selectList(new LambdaQueryWrapper<WmsLoadingOrder>()
                        .eq(warehouseId != null, WmsLoadingOrder::getWarehouseId, warehouseId)
                        .lt(WmsLoadingOrder::getStatus, 30L).orderByAsc(WmsLoadingOrder::getCreateTime).last("LIMIT 5"))
                .forEach(row -> todos.add(todo("LOADING", row.getId(), row.getLoadingNo(), row.getStatus(),
                        "装车任务", row.getCreateTime())));
        return todos.stream()
                .sorted(Comparator.comparing(WmsTodoDTO::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .limit(TODO_LIMIT)
                .toList();
    }

    private List<WmsOutboundTrendDTO> loadTrend(final Long warehouseId) {
        final LocalDate firstDate = LocalDate.now().minusDays(TREND_DAYS - 1L);
        final Map<LocalDate, WmsOutboundTrendDTO> points = new LinkedHashMap<>();
        for (int index = 0; index < TREND_DAYS; index++) {
            final LocalDate date = firstDate.plusDays(index);
            final WmsOutboundTrendDTO point = new WmsOutboundTrendDTO();
            point.setDate(date);
            point.setOrderCount(0L);
            point.setOutboundQty(0L);
            points.put(date, point);
        }
        outboundOrderMapper.selectList(new LambdaQueryWrapper<WmsOutboundOrder>()
                        .eq(warehouseId != null, WmsOutboundOrder::getWarehouseId, warehouseId)
                        .ge(WmsOutboundOrder::getOutboundTime, firstDate.atStartOfDay())
                        .isNotNull(WmsOutboundOrder::getOutboundTime))
                .forEach(row -> {
                    final WmsOutboundTrendDTO point = points.get(row.getOutboundTime().toLocalDate());
                    if (point != null) {
                        point.setOrderCount(point.getOrderCount() + 1L);
                        point.setOutboundQty(point.getOutboundQty() + value(row.getOutboundQty()));
                    }
                });
        return new ArrayList<>(points.values());
    }

    private WmsTodoDTO todo(
            final String type, final Long id, final String bizNo, final Long status,
            final String title, final LocalDateTime createTime) {
        final WmsTodoDTO dto = new WmsTodoDTO();
        dto.setTaskType(type);
        dto.setTaskId(id);
        dto.setBizNo(bizNo);
        dto.setStatus(status);
        dto.setTitle(title);
        dto.setCreateTime(createTime);
        return dto;
    }

    private WmsTaskItemDTO taskItem(
            final Long id, final Long skuId, final Long stationId, final Long plannedQty,
            final Long actualQty, final Long shortageQty, final String batchNo,
            final com.mall.api.wms.dto.WmsBusinessSnapshotDTO snapshot) {
        final WmsTaskItemDTO dto = new WmsTaskItemDTO();
        dto.setId(id);
        dto.setSkuId(skuId);
        dto.setStationId(stationId);
        dto.setPlannedQty(value(plannedQty));
        dto.setActualQty(value(actualQty));
        dto.setShortageQty(value(shortageQty));
        dto.setBatchNo(batchNo);
        dto.setSnapshot(snapshot);
        return dto;
    }

    private String warehouseName(final Long warehouseId) {
        final WmsWarehouse warehouse = warehouseId == null ? null : warehouseMapper.selectById(warehouseId);
        return warehouse == null ? null : warehouse.getWarehouseName();
    }

    private String lineName(final Long lineId) {
        final WmsLine line = lineId == null ? null : lineMapper.selectById(lineId);
        return line == null ? null : line.getLineName();
    }

    private long sum(final List<Long> values) {
        return values.stream().mapToLong(this::value).sum();
    }

    private long value(final Long value) {
        return value == null ? 0L : value;
    }

    private <T> T required(final T value, final String resourceName) {
        if (value == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, resourceName + " not found");
        }
        return value;
    }
}
