package com.mall.supplier.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.supplier.dto.DeliveryOrderDTO;
import com.mall.api.supplier.dto.SupplierCommandResultDTO;
import com.mall.api.supplier.vo.DeliveryShortageVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.security.DataScopeContext;
import com.mall.supplier.convert.SupplierConvert;
import com.mall.supplier.entity.PurDeliveryOrder;
import com.mall.supplier.mapper.PurDeliveryItemMapper;
import com.mall.supplier.mapper.PurDeliveryOrderMapper;
import com.mall.supplier.mapper.PurPurchaseItemMapper;
import com.mall.supplier.mapper.PurPurchaseOrderMapper;
import com.mall.supplier.mapper.PurPurchaseAuditLogMapper;
import com.mall.supplier.entity.PurPurchaseOrder;
import com.mall.supplier.entity.PurPurchaseItem;
import com.mall.supplier.entity.PurDeliveryItem;
import com.mall.supplier.entity.PurPurchaseAuditLog;
import com.mall.api.supplier.vo.DeliveryInboundResultVO;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceImplTest {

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

    @Test
    void submitShortage_rejectsEmptySupplierScope() {
        DataScopeContext.clear();
        final PurPurchaseItem item = new PurPurchaseItem();
        item.setId(1L);
        item.setSupplierId(9L);
        when(purchaseItemMapper.selectById(1L)).thenReturn(item);
        final DeliveryShortageVO command = new DeliveryShortageVO();
        command.setPurchaseItemId(1L);
        command.setShortageQty(1L);
        command.setReason("缺货");
        command.setIdempotentKey("empty-scope");
        assertThrows(BusinessException.class, () -> deliveryService.submitShortage(command));
    }

    @Mock
    private PurDeliveryOrderMapper deliveryOrderMapper;

    @Mock
    private PurDeliveryItemMapper deliveryItemMapper;

    @Mock
    private SupplierConvert supplierConvert;

    @Mock
    private PurPurchaseItemMapper purchaseItemMapper;

    @Mock
    private PurPurchaseOrderMapper purchaseOrderMapper;

    @Mock
    private PurPurchaseAuditLogMapper auditLogMapper;

    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private DeliveryServiceImpl deliveryService;

    @Test
    void pageDeliveryOrders_success() {
        final PurDeliveryOrder order = new PurDeliveryOrder();
        order.setId(771001L);
        order.setDeliveryNo("PDEL_TEST_WAIT");
        final DeliveryOrderDTO orderDTO = new DeliveryOrderDTO();
        orderDTO.setId(771001L);
        orderDTO.setDeliveryNo("PDEL_TEST_WAIT");
        final Page<PurDeliveryOrder> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(order));
        when(deliveryOrderMapper.selectPage(any(), any())).thenReturn(page);
        when(supplierConvert.toDeliveryOrderDTO(order)).thenReturn(orderDTO);

        final PageResult<DeliveryOrderDTO> result = deliveryService.pageDeliveryOrders(null);

        assertEquals(1L, result.getTotal());
        assertEquals("PDEL_TEST_WAIT", result.getList().get(0).getDeliveryNo());
    }

    @Test
    void getDeliveryOrder_notFound_throwNotFound() {
        when(deliveryOrderMapper.selectById(779999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> deliveryService.getDeliveryOrder(779999L));
    }

    @Test
    void submitShortage_rejectsMissingPurchaseItem() {
        when(purchaseItemMapper.selectById(1L)).thenReturn(null);
        DeliveryShortageVO command = new DeliveryShortageVO();
        command.setPurchaseItemId(1L); command.setShortageQty(2L); command.setReason("缺货"); command.setIdempotentKey("shortage-k1");
        assertThrows(BusinessException.class, () -> deliveryService.submitShortage(command));
    }

    @Test
    void applyInboundResult_updatesDeliveryAndPurchaseStatus() {
        PurDeliveryOrder delivery = new PurDeliveryOrder(); delivery.setId(2L); delivery.setDeliveryNo("D2"); delivery.setPurchaseId(3L); delivery.setSupplierId(9L); delivery.setStatus(20L);
        PurPurchaseOrder purchase = new PurPurchaseOrder(); purchase.setId(3L); purchase.setPurchaseStatus(20L);
        PurDeliveryItem deliveryItem = new PurDeliveryItem(); deliveryItem.setId(4L); deliveryItem.setDeliveryId(2L); deliveryItem.setPurchaseItemId(5L); deliveryItem.setDeliveryQty(10L);
        PurPurchaseItem purchaseItem = new PurPurchaseItem(); purchaseItem.setId(5L); purchaseItem.setPurchaseQty(10L); purchaseItem.setReceivedQty(0L); purchaseItem.setRejectedQty(0L);
        when(deliveryOrderMapper.selectByIdForUpdate(2L)).thenReturn(delivery); when(purchaseOrderMapper.selectByIdForUpdate(3L)).thenReturn(purchase);
        when(auditLogMapper.selectOne(any())).thenReturn(null); when(deliveryItemMapper.selectByIdForUpdate(4L)).thenReturn(deliveryItem); when(purchaseItemMapper.selectByIdForUpdate(5L)).thenReturn(purchaseItem);
        when(deliveryItemMapper.selectList(any())).thenReturn(List.of(deliveryItem));
        when(purchaseItemMapper.selectList(any())).thenReturn(List.of(purchaseItem));
        DeliveryInboundResultVO.Item line = new DeliveryInboundResultVO.Item(); line.setDeliveryItemId(4L); line.setReceivedQty(10L); line.setRejectedQty(0L);
        DeliveryInboundResultVO command = new DeliveryInboundResultVO(); command.setDeliveryId(2L); command.setIdempotentKey("inbound-1"); command.setItems(List.of(line));
        deliveryService.applyInboundResult(command);
        assertEquals(40L, delivery.getStatus()); assertEquals(50L, purchase.getPurchaseStatus()); assertEquals(10L, purchaseItem.getReceivedQty());
        verify(deliveryItemMapper).selectByIdForUpdate(4L);
        verify(purchaseItemMapper).selectByIdForUpdate(5L);
    }

    @Test
    void applyInboundResult_accumulatesPartialReceiptAndCompletesAfterRemainingQuantity() {
        final PurDeliveryOrder delivery = delivery(2L, 3L, 20L);
        final PurPurchaseOrder purchase = purchase(3L, 20L);
        final PurDeliveryItem deliveryItem = deliveryItem(4L, 2L, 5L, 10L, 0L, 0L);
        final PurPurchaseItem purchaseItem = purchaseItem(5L, 10L, 0L, 0L);
        stubInboundEntities(delivery, purchase, deliveryItem, purchaseItem);

        final SupplierCommandResultDTO first = deliveryService.applyInboundResult(
                inboundCommand(2L, "partial-1", 4L, 0L));

        assertEquals(30L, first.getStatus());
        assertEquals(30L, delivery.getStatus());
        assertEquals(4L, deliveryItem.getReceivedQty());
        assertEquals(0L, deliveryItem.getDiffQty());
        assertEquals(20L, purchase.getPurchaseStatus());
        assertEquals(4L, purchaseItem.getReceivedQty());
        final ArgumentCaptor<PurPurchaseAuditLog> firstAudit = ArgumentCaptor.forClass(PurPurchaseAuditLog.class);
        verify(auditLogMapper).insert(firstAudit.capture());
        assertEquals(30L, firstAudit.getValue().getAfterStatus());
        assertEquals(0L, firstAudit.getValue().getAuditAccountId());

        final SupplierCommandResultDTO second = deliveryService.applyInboundResult(
                inboundCommand(2L, "partial-2", 6L, 0L));

        assertEquals(40L, second.getStatus());
        assertEquals(40L, delivery.getStatus());
        assertEquals(10L, deliveryItem.getReceivedQty());
        assertEquals(50L, purchase.getPurchaseStatus());
        assertEquals(10L, purchaseItem.getReceivedQty());
        verify(auditLogMapper, times(2)).insert(any(PurPurchaseAuditLog.class));
    }

    @Test
    void applyInboundResult_doesNotCompletePurchaseUntilAllPurchaseLinesAreHandled() {
        final PurDeliveryOrder delivery = delivery(2L, 3L, 20L);
        final PurPurchaseOrder purchase = purchase(3L, 20L);
        final PurDeliveryItem deliveryItem = deliveryItem(4L, 2L, 5L, 10L, 0L, 0L);
        final PurPurchaseItem receivedItem = purchaseItem(5L, 10L, 0L, 0L);
        final PurPurchaseItem outstandingItem = purchaseItem(6L, 2L, 0L, 0L);
        when(deliveryOrderMapper.selectByIdForUpdate(2L)).thenReturn(delivery);
        when(purchaseOrderMapper.selectByIdForUpdate(3L)).thenReturn(purchase);
        when(auditLogMapper.selectOne(any())).thenReturn(null);
        when(deliveryItemMapper.selectByIdForUpdate(4L)).thenReturn(deliveryItem);
        when(purchaseItemMapper.selectByIdForUpdate(5L)).thenReturn(receivedItem);
        when(deliveryItemMapper.selectList(any())).thenReturn(List.of(deliveryItem));
        when(purchaseItemMapper.selectList(any())).thenReturn(List.of(receivedItem, outstandingItem));

        final SupplierCommandResultDTO result = deliveryService.applyInboundResult(
                inboundCommand(2L, "remaining-purchase-line", 10L, 0L));

        assertEquals(40L, result.getStatus());
        assertEquals(40L, delivery.getStatus());
        assertEquals(20L, purchase.getPurchaseStatus());
    }

    @Test
    void applyInboundResult_rejectsQuantityExceedingHistoricalDeliveryReceiptAndRejection() {
        final PurDeliveryOrder delivery = delivery(2L, 3L, 30L);
        final PurPurchaseOrder purchase = purchase(3L, 20L);
        final PurDeliveryItem deliveryItem = deliveryItem(4L, 2L, 5L, 10L, 4L, 2L);
        when(deliveryOrderMapper.selectByIdForUpdate(2L)).thenReturn(delivery);
        when(purchaseOrderMapper.selectByIdForUpdate(3L)).thenReturn(purchase);
        when(auditLogMapper.selectOne(any())).thenReturn(null);
        when(deliveryItemMapper.selectByIdForUpdate(4L)).thenReturn(deliveryItem);

        assertThrows(BusinessException.class, () -> deliveryService.applyInboundResult(
                inboundCommand(2L, "delivery-history-overflow", 4L, 1L)));
    }

    @Test
    void applyInboundResult_returnsRecordedActualStatusForDuplicateIdempotentKey() {
        final PurDeliveryOrder delivery = delivery(2L, 3L, 40L);
        final PurPurchaseOrder purchase = purchase(3L, 20L);
        final PurPurchaseAuditLog existing = new PurPurchaseAuditLog();
        existing.setAfterStatus(30L);
        when(deliveryOrderMapper.selectByIdForUpdate(2L)).thenReturn(delivery);
        when(purchaseOrderMapper.selectByIdForUpdate(3L)).thenReturn(purchase);
        when(auditLogMapper.selectOne(any())).thenReturn(existing);

        final SupplierCommandResultDTO result = deliveryService.applyInboundResult(
                inboundCommand(2L, "partial-1", 4L, 0L));

        assertEquals(30L, result.getStatus());
        verify(deliveryOrderMapper, never()).updateById(any(PurDeliveryOrder.class));
        verify(purchaseOrderMapper, never()).updateById(any(PurPurchaseOrder.class));
        verify(auditLogMapper, never()).insert(any(PurPurchaseAuditLog.class));
    }

    private void stubInboundEntities(final PurDeliveryOrder delivery, final PurPurchaseOrder purchase,
            final PurDeliveryItem deliveryItem, final PurPurchaseItem purchaseItem) {
        when(deliveryOrderMapper.selectByIdForUpdate(delivery.getId())).thenReturn(delivery);
        when(purchaseOrderMapper.selectByIdForUpdate(purchase.getId())).thenReturn(purchase);
        when(auditLogMapper.selectOne(any())).thenReturn(null);
        when(deliveryItemMapper.selectByIdForUpdate(deliveryItem.getId())).thenReturn(deliveryItem);
        when(purchaseItemMapper.selectByIdForUpdate(purchaseItem.getId())).thenReturn(purchaseItem);
        when(deliveryItemMapper.selectList(any())).thenReturn(List.of(deliveryItem));
        when(purchaseItemMapper.selectList(any())).thenReturn(List.of(purchaseItem));
    }

    private PurDeliveryOrder delivery(final Long id, final Long purchaseId, final Long status) {
        final PurDeliveryOrder delivery = new PurDeliveryOrder();
        delivery.setId(id); delivery.setDeliveryNo("D" + id); delivery.setPurchaseId(purchaseId);
        delivery.setSupplierId(9L); delivery.setStatus(status);
        return delivery;
    }

    private PurPurchaseOrder purchase(final Long id, final Long status) {
        final PurPurchaseOrder purchase = new PurPurchaseOrder();
        purchase.setId(id); purchase.setPurchaseStatus(status);
        return purchase;
    }

    private PurDeliveryItem deliveryItem(final Long id, final Long deliveryId, final Long purchaseItemId,
            final Long deliveryQty, final Long receivedQty, final Long rejectedQty) {
        final PurDeliveryItem item = new PurDeliveryItem();
        item.setId(id); item.setDeliveryId(deliveryId); item.setPurchaseItemId(purchaseItemId);
        item.setDeliveryQty(deliveryQty); item.setReceivedQty(receivedQty); item.setDiffQty(rejectedQty);
        return item;
    }

    private PurPurchaseItem purchaseItem(final Long id, final Long purchaseQty, final Long receivedQty,
            final Long rejectedQty) {
        final PurPurchaseItem item = new PurPurchaseItem();
        item.setId(id); item.setPurchaseQty(purchaseQty); item.setReceivedQty(receivedQty);
        item.setRejectedQty(rejectedQty);
        return item;
    }

    private DeliveryInboundResultVO inboundCommand(final Long deliveryId, final String idempotentKey,
            final Long receivedQty, final Long rejectedQty) {
        final DeliveryInboundResultVO.Item line = new DeliveryInboundResultVO.Item();
        line.setDeliveryItemId(4L); line.setReceivedQty(receivedQty); line.setRejectedQty(rejectedQty);
        final DeliveryInboundResultVO command = new DeliveryInboundResultVO();
        command.setDeliveryId(deliveryId); command.setIdempotentKey(idempotentKey); command.setItems(List.of(line));
        return command;
    }
}
