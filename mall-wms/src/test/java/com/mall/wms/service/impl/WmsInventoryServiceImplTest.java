package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.wms.dto.InventoryDTO;
import com.mall.api.wms.dto.InventoryLockDTO;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsInventory;
import com.mall.wms.mapper.WmsInventoryLockMapper;
import com.mall.wms.mapper.WmsInventoryLogMapper;
import com.mall.wms.mapper.WmsInventoryMapper;
import com.mall.wms.mapper.WmsStocktakeOrderMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WmsInventoryServiceImplTest {

    @Mock
    private WmsInventoryMapper inventoryMapper;

    @Mock
    private WmsInventoryLockMapper inventoryLockMapper;

    @Mock
    private WmsInventoryLogMapper inventoryLogMapper;

    @Mock
    private WmsStocktakeOrderMapper stocktakeOrderMapper;

    @Mock
    private WmsConvert wmsConvert;

    @Mock
    private WmsSnapshotReadService snapshotReadService;

    @InjectMocks
    private WmsInventoryServiceImpl wmsInventoryService;

    @Test
    void pageInventories_success() {
        final WmsInventory inventory = new WmsInventory();
        inventory.setId(783002L);
        inventory.setBatchNo("BATCH_INV_SALE");
        final InventoryDTO inventoryDTO = new InventoryDTO();
        inventoryDTO.setId(783002L);
        inventoryDTO.setBatchNo("BATCH_INV_SALE");
        final Page<WmsInventory> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(inventory));
        when(inventoryMapper.selectPage(any(), any())).thenReturn(page);
        when(wmsConvert.toInventoryDTO(inventory)).thenReturn(inventoryDTO);
        when(snapshotReadService.attach(any(), any(PageResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        final PageResult<InventoryDTO> result = wmsInventoryService.pageInventories(null);

        assertEquals(1L, result.getTotal());
        assertEquals("BATCH_INV_SALE", result.getList().get(0).getBatchNo());
    }

    @Test
    void getInventory_notFound_throwNotFound() {
        when(inventoryMapper.selectById(783999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> wmsInventoryService.getInventory(783999L));
    }

    @Test
    void lock_isAtomicAndIdempotentByBizNo() {
        final WmsInventory inventory = new WmsInventory();
        inventory.setId(100L);
        inventory.setWarehouseId(1L);
        inventory.setSkuId(9L);
        when(inventoryLockMapper.selectList(any())).thenReturn(List.of());
        when(inventoryMapper.selectAvailableForUpdate(9L, 1L)).thenReturn(inventory);
        when(inventoryMapper.lockAvailable(100L, 1L)).thenReturn(1);
        final InventoryLockDTO dto = new InventoryLockDTO();
        when(wmsConvert.toInventoryLockDTO(any())).thenReturn(dto);
        final InventoryLockCommandVO item = new InventoryLockCommandVO();
        item.setSkuId(9L);
        item.setQuantity(1L);

        final var first = wmsInventoryService.lock("ORD-1", List.of(item));

        assertEquals(true, first.isSuccess());
        verify(inventoryMapper).lockAvailable(100L, 1L);
        final com.mall.wms.entity.WmsInventoryLock existing = new com.mall.wms.entity.WmsInventoryLock();
        existing.setSkuId(9L);
        existing.setLockQty(1L);
        existing.setLockStatus(10L);
        when(inventoryLockMapper.selectList(any())).thenReturn(List.of(existing));
        final var second = wmsInventoryService.lock("ORD-1", List.of(item));
        assertEquals(true, second.isSuccess());
    }

    @Test
    void lock_whenInventoryInsufficient_throwsConflict() {
        when(inventoryLockMapper.selectList(any())).thenReturn(List.of());
        when(inventoryMapper.selectAvailableForUpdate(9L, 2L)).thenReturn(null);
        final InventoryLockCommandVO item = new InventoryLockCommandVO();
        item.setSkuId(9L);
        item.setQuantity(2L);
        assertThrows(BusinessException.class, () -> wmsInventoryService.lock("ORD-2", List.of(item)));
    }

    @Test
    void lock_rejectsDuplicateSkuInOneRequest() {
        final InventoryLockCommandVO first = new InventoryLockCommandVO();
        first.setSkuId(9L);
        first.setQuantity(1L);
        final InventoryLockCommandVO second = new InventoryLockCommandVO();
        second.setSkuId(9L);
        second.setQuantity(1L);

        assertThrows(BusinessException.class,
                () -> wmsInventoryService.lock("ORD-DUP", List.of(first, second)));
    }

    @Test
    void lockSameBizWithDifferentQuantityRejectsIdempotencyConflict() {
        final com.mall.wms.entity.WmsInventoryLock existing = new com.mall.wms.entity.WmsInventoryLock();
        existing.setSkuId(9L);
        existing.setLockQty(1L);
        existing.setLockStatus(10L);
        when(inventoryLockMapper.selectList(any())).thenReturn(List.of(existing));
        final InventoryLockCommandVO item = new InventoryLockCommandVO();
        item.setSkuId(9L);
        item.setQuantity(2L);

        assertThrows(BusinessException.class,
                () -> wmsInventoryService.lock("ORD-CONFLICT", List.of(item)));
    }

    @Test
    void releaseAndConfirmSold_areIdempotentForTerminalLocks() {
        final var lock = new com.mall.wms.entity.WmsInventoryLock();
        lock.setId(1L);
        lock.setInventoryId(100L);
        lock.setLockQty(1L);
        lock.setLockStatus(10L);
        when(inventoryLockMapper.selectActiveByBizNoForUpdate("ORD-3")).thenReturn(List.of(lock));
        when(inventoryMapper.releaseLocked(100L, 1L)).thenReturn(1);
        wmsInventoryService.release("ORD-3");
        verify(inventoryMapper).releaseLocked(100L, 1L);

        lock.setLockStatus(10L);
        when(inventoryMapper.confirmSold(100L, 1L)).thenReturn(1);
        wmsInventoryService.confirmSold("ORD-3");
        verify(inventoryMapper).confirmSold(100L, 1L);
    }

    @Test
    void releaseOrphanLocks_delegatesInventoryMutationThroughWmsService() {
        final var first = new com.mall.wms.entity.WmsInventoryLock();
        first.setId(11L);
        first.setInventoryId(100L);
        first.setLockQty(2L);
        first.setLockStatus(10L);
        final var second = new com.mall.wms.entity.WmsInventoryLock();
        second.setId(12L);
        second.setInventoryId(101L);
        second.setLockQty(1L);
        second.setLockStatus(10L);
        when(inventoryLockMapper.selectOrphanActiveForUpdate()).thenReturn(List.of(first, second));
        when(inventoryMapper.releaseLocked(100L, 2L)).thenReturn(1);
        when(inventoryMapper.releaseLocked(101L, 1L)).thenReturn(1);

        assertEquals(2, wmsInventoryService.releaseOrphanLocks());
        verify(inventoryMapper).releaseLocked(100L, 2L);
        verify(inventoryMapper).releaseLocked(101L, 1L);
        verify(inventoryLockMapper).updateById(first);
        verify(inventoryLockMapper).updateById(second);
    }
}
