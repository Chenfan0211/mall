package com.mall.supplier.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.supplier.dto.PurchaseOrderDTO;
import com.mall.api.supplier.vo.PurchaseConfirmVO;
import com.mall.api.supplier.vo.DeliveryShortageVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.security.DataScopeContext;
import com.mall.common.page.PageResult;
import com.mall.supplier.convert.SupplierConvert;
import com.mall.supplier.entity.PurPurchaseOrder;
import com.mall.supplier.entity.PurPurchaseItem;
import com.mall.supplier.entity.PurPurchaseShortageRecord;
import com.mall.supplier.entity.SupplierExceptionRecord;
import com.mall.supplier.mapper.PurPurchaseShortageRecordMapper;
import com.mall.supplier.mapper.PurPurchaseReplenishRecordMapper;
import com.mall.supplier.mapper.SupplierExceptionRecordMapper;
import com.mall.supplier.mapper.PurPurchaseAuditLogMapper;
import com.mall.supplier.mapper.PurPurchaseItemMapper;
import com.mall.supplier.mapper.PurPurchaseOrderMapper;
import com.mall.supplier.mapper.PurPurchaseSourceLogMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurchaseServiceImplTest {

    @BeforeEach
    void allowFixtureScope() {
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setAllPlatform(true);
        DataScopeContext.set(scope);
    }

    @AfterEach
    void clearScope() {
        DataScopeContext.clear();
    }

    @Mock
    private PurPurchaseOrderMapper purchaseOrderMapper;

    @Mock
    private PurPurchaseItemMapper purchaseItemMapper;

    @Mock
    private PurPurchaseAuditLogMapper auditLogMapper;

    @Mock
    private PurPurchaseSourceLogMapper sourceLogMapper;

    @Mock
    private SupplierConvert supplierConvert;

    @Mock
    private OutboxPublisher outboxPublisher;

    @Mock
    private PurPurchaseShortageRecordMapper shortageRecordMapper;

    @Mock
    private PurPurchaseReplenishRecordMapper replenishRecordMapper;

    @Mock
    private SupplierExceptionRecordMapper exceptionRecordMapper;

    @InjectMocks
    private PurchaseServiceImpl purchaseService;

    @Test
    void pagePurchaseOrders_success() {
        final PurPurchaseOrder order = new PurPurchaseOrder();
        order.setId(770001L);
        order.setPurchaseNo("PUR_TEST_WAIT_AUDIT");
        final PurchaseOrderDTO orderDTO = new PurchaseOrderDTO();
        orderDTO.setId(770001L);
        orderDTO.setPurchaseNo("PUR_TEST_WAIT_AUDIT");
        final Page<PurPurchaseOrder> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(order));
        when(purchaseOrderMapper.selectPage(any(), any())).thenReturn(page);
        when(supplierConvert.toPurchaseOrderDTO(order)).thenReturn(orderDTO);

        final PageResult<PurchaseOrderDTO> result = purchaseService.pagePurchaseOrders(null);

        assertEquals(1L, result.getTotal());
        assertEquals("PUR_TEST_WAIT_AUDIT", result.getList().get(0).getPurchaseNo());
    }

    @Test
    void getPurchaseOrder_notFound_throwNotFound() {
        when(purchaseOrderMapper.selectById(779999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> purchaseService.getPurchaseOrder(779999L));
    }

    @Test
    void confirmSupply_onlyWaitingAudit() {
        PurPurchaseOrder order = new PurPurchaseOrder();
        order.setId(770001L); order.setSupplierId(9001L); order.setAuditStatus(10L); order.setPurchaseStatus(10L);
        when(purchaseOrderMapper.selectById(770001L)).thenReturn(order);
        PurchaseConfirmVO command = new PurchaseConfirmVO(); command.setPurchaseId(770001L); command.setIdempotentKey("k1");
        final var result = purchaseService.confirmSupply(command);
        assertEquals(20L, order.getAuditStatus());
        assertEquals(20L, order.getPurchaseStatus());
        verify(purchaseOrderMapper).updateById(order);
    }

    @Test
    void confirmSupply_rejectsInvalidStatus() {
        PurPurchaseOrder order = new PurPurchaseOrder(); order.setId(770001L); order.setSupplierId(9001L); order.setAuditStatus(20L);
        when(purchaseOrderMapper.selectById(770001L)).thenReturn(order);
        PurchaseConfirmVO command = new PurchaseConfirmVO(); command.setPurchaseId(770001L); command.setIdempotentKey("k1");
        assertThrows(BusinessException.class, () -> purchaseService.confirmSupply(command));
    }

    @Test
    void submitShortage_persistsRecordsAndException() {
        final PurPurchaseItem item = new PurPurchaseItem();
        item.setId(770002L); item.setPurchaseId(770001L); item.setPurchaseNo("PUR-1");
        item.setSupplierId(9001L); item.setWarehouseId(4401L); item.setSkuId(7501L);
        item.setPurchaseQty(10L); item.setRejectedQty(0L); item.setShortageQty(0L); item.setStatus(1L);
        when(purchaseItemMapper.selectById(770002L)).thenReturn(item);
        final DeliveryShortageVO command = new DeliveryShortageVO();
        command.setPurchaseItemId(770002L); command.setShortageQty(2L); command.setReason("供应不足");
        command.setIdempotentKey("shortage-1");

        purchaseService.submitShortage(command);

        verify(shortageRecordMapper).insert(any(PurPurchaseShortageRecord.class));
        verify(exceptionRecordMapper).insert(any(SupplierExceptionRecord.class));
        verify(outboxPublisher).enqueue(any());
    }
}
