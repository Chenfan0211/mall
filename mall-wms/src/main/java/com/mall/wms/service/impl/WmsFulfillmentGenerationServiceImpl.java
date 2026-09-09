package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.wms.entity.WmsLine;
import com.mall.wms.entity.WmsLineStation;
import com.mall.wms.entity.WmsDeliveryOrder;
import com.mall.wms.entity.WmsDeliveryStation;
import com.mall.wms.entity.WmsLoadingItem;
import com.mall.wms.entity.WmsLoadingOrder;
import com.mall.wms.entity.WmsOutboundOrder;
import com.mall.wms.entity.WmsPickItem;
import com.mall.wms.entity.WmsPickTask;
import com.mall.wms.entity.WmsWaveBatch;
import com.mall.wms.mapper.WmsLineMapper;
import com.mall.wms.mapper.WmsLineStationMapper;
import com.mall.wms.mapper.WmsDeliveryOrderMapper;
import com.mall.wms.mapper.WmsDeliveryStationMapper;
import com.mall.wms.mapper.WmsLoadingItemMapper;
import com.mall.wms.mapper.WmsLoadingOrderMapper;
import com.mall.wms.mapper.WmsOutboundOrderMapper;
import com.mall.wms.mapper.WmsPickItemMapper;
import com.mall.wms.mapper.WmsPickTaskMapper;
import com.mall.wms.mapper.WmsWaveBatchMapper;
import com.mall.wms.service.WmsFulfillmentGenerationService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class WmsFulfillmentGenerationServiceImpl implements WmsFulfillmentGenerationService {

    private final WmsLineMapper lineMapper;
    private final WmsLineStationMapper lineStationMapper;
    private final WmsWaveBatchMapper waveMapper;
    private final WmsPickTaskMapper pickMapper;
    private final WmsPickItemMapper pickItemMapper;
    private final WmsLoadingOrderMapper loadingMapper;
    private final WmsLoadingItemMapper loadingItemMapper;
    private final WmsOutboundOrderMapper outboundMapper;
    private final WmsDeliveryOrderMapper deliveryMapper;
    private final WmsDeliveryStationMapper deliveryStationMapper;
    private final OutboxPublisher outboxPublisher;

    public WmsFulfillmentGenerationServiceImpl(final WmsLineMapper lineMapper,
            final WmsLineStationMapper lineStationMapper,
            final WmsWaveBatchMapper waveMapper, final WmsPickTaskMapper pickMapper,
            final WmsPickItemMapper pickItemMapper, final WmsLoadingOrderMapper loadingMapper,
            final WmsLoadingItemMapper loadingItemMapper, final WmsOutboundOrderMapper outboundMapper,
            final WmsDeliveryOrderMapper deliveryMapper, final WmsDeliveryStationMapper deliveryStationMapper,
            final OutboxPublisher outboxPublisher) {
        this.lineMapper = lineMapper;
        this.lineStationMapper = lineStationMapper;
        this.waveMapper = waveMapper;
        this.pickMapper = pickMapper;
        this.pickItemMapper = pickItemMapper;
        this.loadingMapper = loadingMapper;
        this.loadingItemMapper = loadingItemMapper;
        this.outboundMapper = outboundMapper;
        this.deliveryMapper = deliveryMapper;
        this.deliveryStationMapper = deliveryStationMapper;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    @Transactional
    public int generate(final Command command, final String idempotentKey) {
        if (command == null || command.periodId() == null || !StringUtils.hasText(command.periodNo())
                || command.warehouseId() == null || command.deliveryDate() == null
                || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "截团履约快照参数不完整");
        }
        if (!Long.valueOf(1L).equals(command.stockMode())) {
            return 0;
        }
        final long requiredQty = command.requiredQty() == null ? 0L : command.requiredQty();
        if (requiredQty <= 0L) {
            return 0;
        }
        final List<WmsFulfillmentGenerationService.OrderItem> orderItems = validateOrderItems(command, requiredQty);
        final String waveNo = "WAVE_SYS_" + command.periodNo() + "_" + command.warehouseId();
        final WmsWaveBatch existing = waveMapper.selectOne(new LambdaQueryWrapper<WmsWaveBatch>()
                .eq(WmsWaveBatch::getWaveNo, waveNo));
        if (existing != null) {
            return 0;
        }
        final List<WmsLine> lines = lineMapper.selectList(new LambdaQueryWrapper<WmsLine>()
                .eq(WmsLine::getWarehouseId, command.warehouseId())
                .eq(WmsLine::getStatus, 1L)
                .orderByAsc(WmsLine::getId));
        if (lines.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "仓库未配置可用配送线路");
        }
        final Set<Long> stationIds = orderItems.stream().map(WmsFulfillmentGenerationService.OrderItem::stationId)
                .collect(java.util.stream.Collectors.toCollection(HashSet::new));
        final List<Long> lineIds = lines.stream().map(WmsLine::getId).toList();
        final List<WmsLineStation> lineStations = lineStationMapper.selectList(
                new LambdaQueryWrapper<WmsLineStation>()
                        .in(WmsLineStation::getLineId, lineIds)
                        .in(WmsLineStation::getStationId, stationIds)
                        .eq(WmsLineStation::getStatus, 1L));
        final Map<Long, List<WmsLineStation>> stationsByLine = lineStations.stream()
                .collect(java.util.stream.Collectors.groupingBy(WmsLineStation::getLineId));
        final WmsLine line = lines.stream()
                .filter(candidate -> stationsByLine.getOrDefault(candidate.getId(), List.of()).stream()
                        .map(WmsLineStation::getStationId).collect(java.util.stream.Collectors.toSet())
                        .containsAll(stationIds))
                .findFirst()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.CONFLICT, "没有覆盖全部订单自提点的配送线路"));
        if (line.getDefaultDriverAccountId() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "配送线路未配置默认司机");
        }
        final Map<Long, WmsLineStation> selectedStations = new HashMap<>();
        stationsByLine.getOrDefault(line.getId(), List.of()).forEach(item -> selectedStations.put(item.getStationId(), item));
        final LocalDateTime now = LocalDateTime.now();
        final WmsWaveBatch wave = new WmsWaveBatch();
        wave.setId(IdWorker.getId());
        wave.setWaveNo(waveNo);
        wave.setPeriodId(command.periodId());
        wave.setWarehouseId(command.warehouseId());
        wave.setLineId(line.getId());
        wave.setDeliveryDate(command.deliveryDate());
        wave.setRequiredQty(requiredQty);
        wave.setLockedQty(0L);
        wave.setStatus(10L);
        wave.setCreateTime(now);
        wave.setUpdateTime(now);
        wave.setDeleted(0L);
        try {
            waveMapper.insert(wave);
        } catch (DuplicateKeyException ignored) {
            return 0;
        }
        final WmsPickTask pick = new WmsPickTask();
        pick.setId(IdWorker.getId());
        pick.setPickNo("PICK_SYS_" + waveNo);
        pick.setWaveId(wave.getId());
        pick.setWarehouseId(command.warehouseId());
        pick.setLineId(line.getId());
        pick.setRequiredQty(requiredQty);
        pick.setActualQty(0L);
        pick.setShortageQty(0L);
        pick.setStatus(10L);
        pick.setCreateTime(now);
        pick.setUpdateTime(now);
        pick.setDeleted(0L);
        pickMapper.insert(pick);
        aggregateBySku(orderItems).forEach((skuId, quantity) -> {
            final WmsPickItem item = new WmsPickItem();
            item.setId(IdWorker.getId());
            item.setPickId(pick.getId());
            item.setSkuId(skuId);
            item.setRequiredQty(quantity);
            item.setActualQty(0L);
            item.setShortageQty(0L);
            item.setCreateTime(now);
            item.setUpdateTime(now);
            item.setDeleted(0L);
            pickItemMapper.insert(item);
        });
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(IdWorker.getId());
        loading.setLoadingNo("LOAD_SYS_" + waveNo);
        loading.setWaveId(wave.getId());
        loading.setWarehouseId(command.warehouseId());
        loading.setLineId(line.getId());
        loading.setDeliveryDate(command.deliveryDate());
        loading.setRequiredQty(requiredQty);
        loading.setActualQty(0L);
        loading.setStatus(10L);
        loading.setCreateTime(now);
        loading.setUpdateTime(now);
        loading.setDeleted(0L);
        loadingMapper.insert(loading);
        aggregateByStationSku(orderItems).forEach((key, quantity) -> {
            final WmsLoadingItem item = new WmsLoadingItem();
            item.setId(IdWorker.getId());
            item.setLoadingId(loading.getId());
            item.setStationId(key.stationId());
            item.setSkuId(key.skuId());
            item.setRequiredQty(quantity);
            item.setActualQty(0L);
            item.setOutboundQty(0L);
            item.setCreateTime(now);
            item.setUpdateTime(now);
            item.setDeleted(0L);
            loadingItemMapper.insert(item);
        });
        final WmsOutboundOrder outbound = new WmsOutboundOrder();
        outbound.setId(IdWorker.getId());
        outbound.setOutboundNo("OUT_SYS_" + waveNo);
        outbound.setLoadingId(loading.getId());
        outbound.setWarehouseId(command.warehouseId());
        outbound.setLineId(line.getId());
        outbound.setOutboundQty(0L);
        outbound.setStatus(10L);
        outbound.setIdempotentKey("GENERATED-" + command.periodNo() + "-" + command.warehouseId());
        outbound.setCreateTime(now);
        outbound.setUpdateTime(now);
        outbound.setDeleted(0L);
        outboundMapper.insert(outbound);
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(IdWorker.getId());
        delivery.setDeliveryNo("DELIVERY_SYS_" + waveNo);
        delivery.setOutboundId(outbound.getId());
        delivery.setLoadingId(loading.getId());
        delivery.setWarehouseId(command.warehouseId());
        delivery.setLineId(line.getId());
        delivery.setDriverAccountId(line.getDefaultDriverAccountId());
        delivery.setDeliveryDate(command.deliveryDate());
        delivery.setStatus(10L);
        delivery.setCreateTime(now);
        delivery.setUpdateTime(now);
        delivery.setDeleted(0L);
        deliveryMapper.insert(delivery);
        final Map<Long, WmsDeliveryStation> deliveryStationByStation = new HashMap<>();
        stationIds.stream().map(selectedStations::get)
                .sorted(Comparator.comparing(WmsLineStation::getDeliverySort).thenComparing(WmsLineStation::getStationId))
                .forEach(lineStation -> {
                    final WmsDeliveryStation station = new WmsDeliveryStation();
                    station.setId(IdWorker.getId());
                    station.setDeliveryId(delivery.getId());
                    station.setStationId(lineStation.getStationId());
                    station.setDeliverySort(lineStation.getDeliverySort());
                    station.setStatus(10L);
                    station.setCreateTime(now);
                    station.setUpdateTime(now);
                    station.setDeleted(0L);
                    deliveryStationMapper.insert(station);
                    deliveryStationByStation.put(station.getStationId(), station);
                });
        final List<Map<String, Object>> bindings = new ArrayList<>();
        for (final WmsFulfillmentGenerationService.OrderItem orderItem : orderItems) {
            final WmsDeliveryStation station = deliveryStationByStation.get(orderItem.stationId());
            final Map<String, Object> binding = new LinkedHashMap<>();
            binding.put("orderId", orderItem.orderId());
            binding.put("orderItemId", orderItem.orderItemId());
            binding.put("stationId", orderItem.stationId());
            binding.put("skuId", orderItem.skuId());
            binding.put("requiredQty", orderItem.requiredQty());
            binding.put("waveId", wave.getId());
            binding.put("pickTaskId", pick.getId());
            binding.put("loadingId", loading.getId());
            binding.put("outboundId", outbound.getId());
            binding.put("deliveryId", delivery.getId());
            binding.put("deliveryStationId", station.getId());
            bindings.add(binding);
        }
        outboxPublisher.enqueue(new EventEnvelope("ORDER-ITEM-DELIVERY-BOUND-" + command.periodNo(),
                idempotentKey, command.periodNo(), "ORDER_ITEM_DELIVERY_BOUND", 1, now,
                Map.of("periodId", command.periodId(), "warehouseId", command.warehouseId(),
                        "bindings", bindings)));
        return 1;
    }

    private static List<WmsFulfillmentGenerationService.OrderItem> validateOrderItems(
            final WmsFulfillmentGenerationService.Command command, final long requiredQty) {
        final List<WmsFulfillmentGenerationService.OrderItem> items = command.orderItems();
        if (items == null || items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "履约快照缺少订单商品行");
        }
        long total = 0L;
        final Set<Long> ids = new HashSet<>();
        for (final WmsFulfillmentGenerationService.OrderItem item : items) {
            if (item == null || item.orderId() == null || item.orderId() <= 0L
                    || item.orderItemId() == null || item.orderItemId() <= 0L || !ids.add(item.orderItemId())
                    || item.stationId() == null || item.stationId() <= 0L
                    || item.skuId() == null || item.skuId() <= 0L
                    || item.requiredQty() == null || item.requiredQty() <= 0L) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "履约快照订单商品行非法");
            }
            total = Math.addExact(total, item.requiredQty());
        }
        if (total != requiredQty) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "履约快照商品行数量与汇总数量不一致");
        }
        return List.copyOf(items);
    }

    private static Map<Long, Long> aggregateBySku(final List<WmsFulfillmentGenerationService.OrderItem> items) {
        final Map<Long, Long> result = new LinkedHashMap<>();
        items.forEach(item -> result.merge(item.skuId(), item.requiredQty(), Math::addExact));
        return result;
    }

    private static Map<StationSku, Long> aggregateByStationSku(
            final List<WmsFulfillmentGenerationService.OrderItem> items) {
        final Map<StationSku, Long> result = new LinkedHashMap<>();
        items.forEach(item -> result.merge(new StationSku(item.stationId(), item.skuId()),
                item.requiredQty(), Math::addExact));
        return result;
    }

    private record StationSku(Long stationId, Long skuId) { }
}
