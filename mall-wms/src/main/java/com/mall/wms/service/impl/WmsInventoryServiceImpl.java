package com.mall.wms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.wms.dto.InventoryDTO;
import com.mall.api.wms.dto.InventoryLockDTO;
import com.mall.api.wms.dto.InventoryLogDTO;
import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.api.wms.dto.StocktakeOrderDTO;
import com.mall.api.wms.vo.WmsInventoryQueryVO;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.page.PageResult;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsInventory;
import com.mall.wms.entity.WmsInventoryLock;
import com.mall.wms.entity.WmsInventoryLog;
import com.mall.wms.entity.WmsStocktakeOrder;
import com.mall.wms.mapper.WmsInventoryLockMapper;
import com.mall.wms.mapper.WmsInventoryLogMapper;
import com.mall.wms.mapper.WmsInventoryMapper;
import com.mall.wms.mapper.WmsStocktakeOrderMapper;
import com.mall.wms.service.WmsInventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class WmsInventoryServiceImpl extends WmsReadSupport implements WmsInventoryService {

    private static final long LOCKING = 10L;
    private static final long RELEASED = 20L;
    private static final long SOLD = 30L;
    private static final long BIZ_ORDER = 1L;

    private final WmsInventoryMapper inventoryMapper;
    private final WmsInventoryLockMapper inventoryLockMapper;
    private final WmsInventoryLogMapper inventoryLogMapper;
    private final WmsStocktakeOrderMapper stocktakeOrderMapper;
    private final WmsConvert wmsConvert;
    private final WmsSnapshotReadService snapshotReadService;

    public WmsInventoryServiceImpl(
            final WmsInventoryMapper inventoryMapper,
            final WmsInventoryLockMapper inventoryLockMapper,
            final WmsInventoryLogMapper inventoryLogMapper,
            final WmsStocktakeOrderMapper stocktakeOrderMapper,
            final WmsConvert wmsConvert,
            final WmsSnapshotReadService snapshotReadService) {
        this.inventoryMapper = inventoryMapper;
        this.inventoryLockMapper = inventoryLockMapper;
        this.inventoryLogMapper = inventoryLogMapper;
        this.stocktakeOrderMapper = stocktakeOrderMapper;
        this.wmsConvert = wmsConvert;
        this.snapshotReadService = snapshotReadService;
    }

    @Override
    public PageResult<InventoryDTO> pageInventories(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInventory> wrapper = new LambdaQueryWrapper<WmsInventory>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsInventory::getBatchNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWarehouseId() != null, WmsInventory::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getZoneId() != null, WmsInventory::getZoneId, safeQuery.getZoneId())
                .eq(safeQuery.getLocationId() != null, WmsInventory::getLocationId, safeQuery.getLocationId())
                .eq(safeQuery.getSkuId() != null, WmsInventory::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getSupplierId() != null, WmsInventory::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getInventoryStatus() != null, WmsInventory::getInventoryStatus,
                        safeQuery.getInventoryStatus())
                .orderByDesc(WmsInventory::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY,
                toPage(safeQuery, inventoryMapper, wrapper, wmsConvert::toInventoryDTO));
    }

    @Override
    public InventoryDTO getInventory(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY,
                getById(id, inventoryMapper, wmsConvert::toInventoryDTO, "Inventory"));
    }

    @Override
    public PageResult<InventoryLockDTO> pageInventoryLocks(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInventoryLock> wrapper = new LambdaQueryWrapper<WmsInventoryLock>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(WmsInventoryLock::getLockNo, safeQuery.getKeyword())
                        .or()
                        .like(WmsInventoryLock::getBizNo, safeQuery.getKeyword()))
                .eq(safeQuery.getWarehouseId() != null, WmsInventoryLock::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getSkuId() != null, WmsInventoryLock::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getBizType() != null, WmsInventoryLock::getBizType, safeQuery.getBizType())
                .eq(StringUtils.hasText(safeQuery.getBizNo()), WmsInventoryLock::getBizNo, safeQuery.getBizNo())
                .eq(safeQuery.getLockStatus() != null, WmsInventoryLock::getLockStatus,
                        safeQuery.getLockStatus())
                .orderByDesc(WmsInventoryLock::getId);
        return toPage(safeQuery, inventoryLockMapper, wrapper, wmsConvert::toInventoryLockDTO);
    }

    @Override
    public InventoryLockDTO getInventoryLock(final Long id) {
        return getById(id, inventoryLockMapper, wmsConvert::toInventoryLockDTO, "InventoryLock");
    }

    @Override
    public PageResult<InventoryLogDTO> pageInventoryLogs(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsInventoryLog> wrapper = new LambdaQueryWrapper<WmsInventoryLog>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(WmsInventoryLog::getLogNo, safeQuery.getKeyword())
                        .or()
                        .like(WmsInventoryLog::getBizNo, safeQuery.getKeyword()))
                .eq(safeQuery.getWarehouseId() != null, WmsInventoryLog::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getZoneId() != null, WmsInventoryLog::getZoneId, safeQuery.getZoneId())
                .eq(safeQuery.getLocationId() != null, WmsInventoryLog::getLocationId,
                        safeQuery.getLocationId())
                .eq(safeQuery.getSkuId() != null, WmsInventoryLog::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getChangeType() != null, WmsInventoryLog::getChangeType,
                        safeQuery.getChangeType())
                .eq(StringUtils.hasText(safeQuery.getBizNo()), WmsInventoryLog::getBizNo, safeQuery.getBizNo())
                .orderByDesc(WmsInventoryLog::getId);
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY_LOG,
                toPage(safeQuery, inventoryLogMapper, wrapper, wmsConvert::toInventoryLogDTO));
    }

    @Override
    public InventoryLogDTO getInventoryLog(final Long id) {
        return snapshotReadService.attach(WmsSnapshotReadService.INVENTORY_LOG,
                getById(id, inventoryLogMapper, wmsConvert::toInventoryLogDTO, "InventoryLog"));
    }

    @Override
    public PageResult<StocktakeOrderDTO> pageStocktakeOrders(final WmsInventoryQueryVO query) {
        final WmsInventoryQueryVO safeQuery = safeQuery(query);
        final LambdaQueryWrapper<WmsStocktakeOrder> wrapper = new LambdaQueryWrapper<WmsStocktakeOrder>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), WmsStocktakeOrder::getStocktakeNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getWarehouseId() != null, WmsStocktakeOrder::getWarehouseId,
                        safeQuery.getWarehouseId())
                .eq(safeQuery.getSkuId() != null, WmsStocktakeOrder::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getStatus() != null, WmsStocktakeOrder::getStatus, safeQuery.getStatus())
                .orderByDesc(WmsStocktakeOrder::getId);
        return toPage(safeQuery, stocktakeOrderMapper, wrapper, wmsConvert::toStocktakeOrderDTO);
    }

    @Override
    public StocktakeOrderDTO getStocktakeOrder(final Long id) {
        return getById(id, stocktakeOrderMapper, wmsConvert::toStocktakeOrderDTO, "StocktakeOrder");
    }

    @Override
    @Transactional
    public InventoryLockResult lock(final String bizNo, final List<InventoryLockCommandVO> items) {
        if (!StringUtils.hasText(bizNo) || items == null || items.isEmpty()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "业务编号和锁定明细不能为空");
        }
        final List<WmsInventoryLock> existing = inventoryLockMapper.selectList(new LambdaQueryWrapper<WmsInventoryLock>()
                .eq(WmsInventoryLock::getBizNo, bizNo).eq(WmsInventoryLock::getBizType, BIZ_ORDER));
        if (!existing.isEmpty()) {
            if (existing.stream().anyMatch(lock -> Objects.equals(lock.getLockStatus(), RELEASED))) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "库存锁定已释放，不能重复锁定");
            }
            return InventoryLockResult.success(bizNo, existing.stream().map(wmsConvert::toInventoryLockDTO).toList());
        }
        final List<InventoryLockDTO> result = new ArrayList<>();
        for (final InventoryLockCommandVO item : items) {
            if (item == null || item.getSkuId() == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessException(CommonErrorCode.PARAM_ERROR, "库存锁定数量必须大于0");
            }
            final WmsInventory inventory = inventoryMapper.selectAvailableForUpdate(item.getSkuId(), item.getQuantity());
            if (inventory == null || inventoryMapper.lockAvailable(inventory.getId(), item.getQuantity()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "SKU库存不足: " + item.getSkuId());
            }
            final LocalDateTime now = LocalDateTime.now();
            final WmsInventoryLock lock = new WmsInventoryLock();
            lock.setId(IdWorker.getId());
            lock.setLockNo("LOCK-" + bizNo + "-" + item.getSkuId());
            lock.setWarehouseId(inventory.getWarehouseId());
            lock.setInventoryId(inventory.getId());
            lock.setSkuId(item.getSkuId());
            lock.setBizType(BIZ_ORDER);
            lock.setBizNo(bizNo);
            lock.setLockQty(item.getQuantity());
            lock.setReleaseQty(0L);
            lock.setLockStatus(LOCKING);
            lock.setCreateTime(now);
            lock.setUpdateTime(now);
            inventoryLockMapper.insert(lock);
            final InventoryLockDTO dto = wmsConvert.toInventoryLockDTO(lock);
            result.add(dto == null ? new InventoryLockDTO() : dto);
        }
        return InventoryLockResult.success(bizNo, result);
    }

    @Override
    @Transactional
    public void release(final String bizNo) {
        final List<WmsInventoryLock> locks = activeLocks(bizNo);
        for (final WmsInventoryLock lock : locks) {
            if (inventoryMapper.releaseLocked(lock.getInventoryId(), lock.getLockQty()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "库存释放失败: " + lock.getLockNo());
            }
            lock.setReleaseQty(lock.getLockQty());
            lock.setLockStatus(RELEASED);
            lock.setUpdateTime(LocalDateTime.now());
            inventoryLockMapper.updateById(lock);
        }
    }

    @Override
    @Transactional
    public void confirmSold(final String bizNo) {
        final List<WmsInventoryLock> locks = activeLocks(bizNo);
        for (final WmsInventoryLock lock : locks) {
            if (inventoryMapper.confirmSold(lock.getInventoryId(), lock.getLockQty()) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "库存扣减失败: " + lock.getLockNo());
            }
            lock.setLockStatus(SOLD);
            lock.setUpdateTime(LocalDateTime.now());
            inventoryLockMapper.updateById(lock);
        }
    }

    private List<WmsInventoryLock> activeLocks(final String bizNo) {
        if (!StringUtils.hasText(bizNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "业务编号不能为空");
        }
        return inventoryLockMapper.selectList(new LambdaQueryWrapper<WmsInventoryLock>()
                .eq(WmsInventoryLock::getBizNo, bizNo).eq(WmsInventoryLock::getBizType, BIZ_ORDER)
                .eq(WmsInventoryLock::getLockStatus, LOCKING));
    }

    private WmsInventoryQueryVO safeQuery(final WmsInventoryQueryVO query) {
        return query == null ? new WmsInventoryQueryVO() : query;
    }
}
