package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.WmsBusinessSnapshotDTO;
import com.mall.api.wms.dto.WmsSnapshotAware;
import com.mall.common.page.PageResult;
import com.mall.wms.entity.WmsBusinessSnapshot;
import com.mall.wms.mapper.WmsBusinessSnapshotMapper;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class WmsSnapshotReadService {

    public static final String INBOUND_ORDER = "INBOUND_ORDER";
    public static final String INBOUND_ITEM = "INBOUND_ITEM";
    public static final String PUTAWAY_TASK = "PUTAWAY_TASK";
    public static final String INVENTORY = "INVENTORY";
    public static final String INVENTORY_LOG = "INVENTORY_LOG";
    public static final String PICK_ITEM = "PICK_ITEM";
    public static final String LOADING_ITEM = "LOADING_ITEM";
    public static final String DELIVERY_STATION = "DELIVERY_STATION";
    public static final String RETURN_HANDOVER = "RETURN_HANDOVER";
    public static final String OPERATION_LOG = "OPERATION_LOG";
    public static final String WAREHOUSE = "WAREHOUSE";
    public static final String PICK_TASK = "PICK_TASK";
    public static final String LOADING_ORDER = "LOADING_ORDER";
    public static final String OUTBOUND_ORDER = "OUTBOUND_ORDER";
    public static final String DELIVERY_ORDER = "DELIVERY_ORDER";

    private final WmsBusinessSnapshotMapper snapshotMapper;

    public WmsSnapshotReadService(final WmsBusinessSnapshotMapper snapshotMapper) {
        this.snapshotMapper = snapshotMapper;
    }

    public void attach(final String businessType, final List<? extends WmsSnapshotAware> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        final List<Long> ids = rows.stream().map(WmsSnapshotAware::getId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        final Map<Long, WmsBusinessSnapshotDTO> snapshots = snapshotMapper.selectList(
                        new LambdaQueryWrapper<WmsBusinessSnapshot>()
                                .eq(WmsBusinessSnapshot::getBusinessType, businessType)
                                .in(WmsBusinessSnapshot::getBusinessId, ids))
                .stream()
                .map(this::toDto)
                .collect(Collectors.toMap(WmsBusinessSnapshotDTO::getBusinessId, Function.identity(),
                        (left, right) -> left));
        rows.forEach(row -> row.setSnapshot(snapshots.get(row.getId())));
    }

    public <T extends WmsSnapshotAware> PageResult<T> attach(
            final String businessType,
            final PageResult<T> page) {
        attach(businessType, page.getList());
        return page;
    }

    public <T extends WmsSnapshotAware> T attach(final String businessType, final T row) {
        if (row != null) {
            attach(businessType, List.of(row));
        }
        return row;
    }

    private WmsBusinessSnapshotDTO toDto(final WmsBusinessSnapshot row) {
        final WmsBusinessSnapshotDTO dto = new WmsBusinessSnapshotDTO();
        dto.setBusinessType(row.getBusinessType());
        dto.setBusinessId(row.getBusinessId());
        dto.setProductId(row.getProductId());
        dto.setSkuId(row.getSkuId());
        dto.setSupplierId(row.getSupplierId());
        dto.setStationId(row.getStationId());
        dto.setAccountId(row.getAccountId());
        dto.setProductName(row.getProductName());
        dto.setSkuNo(row.getSkuNo());
        dto.setSkuName(row.getSkuName());
        dto.setSpecText(row.getSpecText());
        dto.setUnitName(row.getUnitName());
        dto.setBarcode(row.getBarcode());
        dto.setImageUrl(row.getImageUrl());
        dto.setSupplierName(row.getSupplierName());
        dto.setStationName(row.getStationName());
        dto.setStationAddress(row.getStationAddress());
        dto.setStationContactName(row.getStationContactName());
        dto.setStationContactMobile(row.getStationContactMobile());
        dto.setAccountName(row.getAccountName());
        dto.setLocationName(row.getLocationName());
        return dto;
    }
}
