package com.mall.sale.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.sale.dto.PeriodSnapshotDTO;
import com.mall.api.sale.dto.PublishPeriodDTO;
import com.mall.api.sale.vo.PublishPeriodQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.sale.convert.SaleConvert;
import com.mall.sale.entity.SalePeriodSnapshot;
import com.mall.sale.entity.SalePublishPeriod;
import com.mall.sale.mapper.SalePeriodSnapshotMapper;
import com.mall.sale.mapper.SalePublishPeriodMapper;
import com.mall.sale.mapper.SalePublishSkuMapper;
import com.mall.sale.entity.SalePublishSku;
import com.mall.sale.service.PublishPeriodService;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.time.LocalDateTime;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class PublishPeriodServiceImpl implements PublishPeriodService {

    private final SalePublishPeriodMapper publishPeriodMapper;
    private final SalePeriodSnapshotMapper periodSnapshotMapper;
    private final SaleConvert saleConvert;
    private final SalePublishSkuMapper publishSkuMapper;
    private final OutboxPublisher outboxPublisher;

    public PublishPeriodServiceImpl(
            final SalePublishPeriodMapper publishPeriodMapper,
            final SalePeriodSnapshotMapper periodSnapshotMapper,
            final SaleConvert saleConvert,
            final SalePublishSkuMapper publishSkuMapper,
            final OutboxPublisher outboxPublisher) {
        this.publishPeriodMapper = publishPeriodMapper;
        this.periodSnapshotMapper = periodSnapshotMapper;
        this.saleConvert = saleConvert;
        this.publishSkuMapper = publishSkuMapper;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    public PageResult<PublishPeriodDTO> pagePeriods(final PublishPeriodQueryVO query) {
        final PublishPeriodQueryVO safeQuery = query == null ? new PublishPeriodQueryVO() : query;
        final LambdaQueryWrapper<SalePublishPeriod> wrapper = new LambdaQueryWrapper<SalePublishPeriod>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(SalePublishPeriod::getPeriodName, safeQuery.getKeyword())
                        .or()
                        .like(SalePublishPeriod::getPeriodNo, safeQuery.getKeyword()))
                .eq(safeQuery.getRegionId() != null, SalePublishPeriod::getRegionId, safeQuery.getRegionId())
                .eq(safeQuery.getCityId() != null, SalePublishPeriod::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getWarehouseId() != null, SalePublishPeriod::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getStockMode() != null, SalePublishPeriod::getStockMode, safeQuery.getStockMode())
                .eq(safeQuery.getStatus() != null, SalePublishPeriod::getStatus, safeQuery.getStatus())
                .orderByDesc(SalePublishPeriod::getId);
        final Page<SalePublishPeriod> page = publishPeriodMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(saleConvert::toPublishPeriodDTO)
                .toList());
    }

    @Override
    public PublishPeriodDTO getPeriod(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "团期ID不能为空");
        }
        final SalePublishPeriod period = publishPeriodMapper.selectById(id);
        if (period == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "团期不存在");
        }
        return saleConvert.toPublishPeriodDTO(period);
    }

    @Override
    public List<PeriodSnapshotDTO> listSnapshots(final Long periodId) {
        if (periodId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "团期ID不能为空");
        }
        final LambdaQueryWrapper<SalePeriodSnapshot> wrapper = new LambdaQueryWrapper<SalePeriodSnapshot>()
                .eq(SalePeriodSnapshot::getPeriodId, periodId)
                .orderByAsc(SalePeriodSnapshot::getSnapshotNode)
                .orderByAsc(SalePeriodSnapshot::getId);
        return periodSnapshotMapper.selectList(wrapper).stream().map(saleConvert::toPeriodSnapshotDTO).toList();
    }

    @Override
    @Transactional
    public int closePeriod(final String periodNo, final String idempotentKey) {
        if (!StringUtils.hasText(periodNo) || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "团期编号和幂等键不能为空");
        }
        final SalePublishPeriod period = publishPeriodMapper.selectByPeriodNoForUpdate(periodNo);
        if (period == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "团期不存在");
        }
        if (Long.valueOf(40L).equals(period.getStatus())) {
            return 0;
        }
        if (!Long.valueOf(20L).equals(period.getStatus())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "仅已发布团期可以截团");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (period.getActualCutoffTime() == null || period.getActualCutoffTime().isAfter(now)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "团期尚未到截团时间");
        }
        if (publishPeriodMapper.closePublishedPeriod(period.getId(), now) != 1) {
            return 0;
        }
        final List<SalePublishSku> skus = publishSkuMapper.selectList(
                new LambdaQueryWrapper<SalePublishSku>()
                        .eq(SalePublishSku::getPeriodId, period.getId())
                        .eq(SalePublishSku::getStatus, 1L)
                        .orderByAsc(SalePublishSku::getId));
        final List<Map<String, Object>> items = skus.stream().map(sku -> {
            final Map<String, Object> item = new LinkedHashMap<>();
            item.put("periodSkuId", sku.getId());
            item.put("productId", sku.getProductId());
            item.put("skuId", sku.getSkuId());
            item.put("supplierId", sku.getSupplierId());
            item.put("purchasePrice", sku.getPurchasePrice());
            item.put("soldQty", sku.getSoldQty() == null ? 0L : sku.getSoldQty());
            item.put("lockedQty", sku.getLockedQty() == null ? 0L : sku.getLockedQty());
            return item;
        }).toList();
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("periodId", period.getId());
        payload.put("periodNo", period.getPeriodNo());
        payload.put("stockMode", period.getStockMode());
        payload.put("warehouseId", period.getWarehouseId());
        payload.put("regionId", period.getRegionId());
        payload.put("cityId", period.getCityId());
        payload.put("deliveryDate", period.getDeliveryDate());
        payload.put("cutoffAt", now);
        payload.put("idempotentKey", idempotentKey);
        payload.put("items", items);
        outboxPublisher.enqueue(new EventEnvelope("SALE-CLOSED-" + periodNo, null, periodNo,
                "SALE_PERIOD_CLOSED", 1, now, payload));
        return 1;
    }
}
