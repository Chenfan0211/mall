package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mall.api.wms.dto.InboundOrderDTO;
import com.mall.api.wms.vo.WmsInboundReceiptCommand;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsInboundItem;
import com.mall.wms.entity.WmsInboundOrder;
import com.mall.wms.entity.WmsReceiveRecord;
import com.mall.wms.mapper.WmsInboundItemMapper;
import com.mall.wms.mapper.WmsInboundOrderMapper;
import com.mall.wms.mapper.WmsOperationLogMapper;
import com.mall.wms.mapper.WmsPutawayTaskMapper;
import com.mall.wms.mapper.WmsQualityFileMapper;
import com.mall.wms.mapper.WmsReceiveRecordMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import com.mall.common.security.DataScopeContext;

@ExtendWith(MockitoExtension.class)
class WmsInboundRowReceiptTest {
    @Mock WmsInboundOrderMapper orderMapper;
    @Mock WmsInboundItemMapper itemMapper;
    @Mock WmsReceiveRecordMapper receiveMapper;
    @Mock WmsQualityFileMapper qualityMapper;
    @Mock WmsPutawayTaskMapper putawayMapper;
    @Mock WmsConvert convert;
    @Mock WmsSnapshotReadService snapshot;
    @Mock WmsOperationLogMapper logMapper;
    @Mock OutboxPublisher outbox;

    @BeforeEach
    void authenticatedOperator() {
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setAccountId(700008L);
        DataScopeContext.set(scope);
    }

    @AfterEach
    void clearAuthenticatedOperator() {
        DataScopeContext.clear();
    }

    @Test
    void receivesByItemAndKeepsInboundReceivingForPartialBatch() {
        final WmsInboundServiceImpl service = service();
        final WmsInboundOrder order = order(100L, 20L);
        final WmsInboundItem first = item(11L, 101L, 5L);
        final WmsInboundItem second = item(12L, 202L, 5L);
        when(orderMapper.selectByIdForUpdate(100L)).thenReturn(order);
        when(itemMapper.selectByIdForUpdate(11L)).thenReturn(first);
        when(itemMapper.selectByIdForUpdate(12L)).thenReturn(second);
        when(receiveMapper.selectOne(any())).thenReturn(null);
        when(convert.toInboundOrderDTO(order)).thenReturn(new InboundOrderDTO());

        final WmsInboundReceiptCommand command = command("batch-1", line(11L, 3L, 0L, 0L), line(12L, 0L, 2L, 0L));
        service.receiveInbound(100L, command);

        assertEquals(3L, first.getReceivedQty());
        assertEquals(2L, second.getRejectedQty());
        assertEquals(30L, order.getStatus());
        verify(outbox).enqueue(any());
    }

    @Test
    void rejectsCumulativeQuantityOverExpected() {
        final WmsInboundServiceImpl service = service();
        final WmsInboundOrder order = order(101L, 30L);
        final WmsInboundItem item = item(13L, 303L, 2L);
        item.setReceivedQty(2L);
        when(orderMapper.selectByIdForUpdate(101L)).thenReturn(order);
        when(itemMapper.selectByIdForUpdate(13L)).thenReturn(item);

        final WmsInboundReceiptCommand command = command("batch-2", line(13L, 1L, 0L, 0L));
        assertThrows(BusinessException.class, () -> service.receiveInbound(101L, command));
    }

    @Test
    void rejectsReceiptBeforeInboundArrives() {
        final WmsInboundServiceImpl service = service();
        when(orderMapper.selectByIdForUpdate(104L)).thenReturn(order(104L, 10L));

        assertThrows(BusinessException.class,
                () -> service.receiveInbound(104L, command("batch-before-arrival", line(16L, 1L, 0L, 0L))));
    }

    @Test
    void rejectsMissingInboundWithoutUnlockedFallback() {
        final WmsInboundServiceImpl service = service();
        when(orderMapper.selectByIdForUpdate(105L)).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> service.receiveInbound(105L, command("batch-missing", line(17L, 1L, 0L, 0L))));
    }

    @Test
    void completedInboundRejectsASecondReceiptWithANewBatchKey() {
        final WmsInboundServiceImpl service = service();
        when(orderMapper.selectByIdForUpdate(102L)).thenReturn(order(102L, 40L));
        when(receiveMapper.selectOne(any())).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> service.receiveInbound(102L, command("new-batch", line(14L, 1L, 0L, 0L))));
    }

    @Test
    void completedInboundReturnsOriginalResultForTheSameReceiptBatch() {
        final WmsInboundServiceImpl service = service();
        final WmsInboundOrder completed = order(103L, 40L);
        when(orderMapper.selectByIdForUpdate(103L)).thenReturn(completed);
        when(receiveMapper.selectOne(any())).thenReturn(new WmsReceiveRecord());
        when(convert.toInboundOrderDTO(completed)).thenReturn(new InboundOrderDTO());

        assertDoesNotThrow(
                () -> service.receiveInbound(103L, command("same-batch", line(15L, 1L, 0L, 0L))));
    }

    private WmsInboundServiceImpl service() {
        return new WmsInboundServiceImpl(orderMapper, itemMapper, receiveMapper, qualityMapper, putawayMapper,
                convert, snapshot, logMapper, outbox);
    }

    private static WmsInboundOrder order(final long id, final long status) {
        final WmsInboundOrder value = new WmsInboundOrder();
        value.setId(id); value.setStatus(status); value.setWarehouseId(1L); value.setInboundNo("INB-" + id);
        return value;
    }

    private static WmsInboundItem item(final long id, final long sku, final long expected) {
        final WmsInboundItem value = new WmsInboundItem();
        value.setId(id); value.setInboundId(100L); value.setSkuId(sku); value.setExpectedQty(expected);
        value.setReceivedQty(0L); value.setRejectedQty(0L); value.setDamagedQty(0L);
        return value;
    }

    private static WmsInboundReceiptCommand command(final String key, final WmsInboundReceiptCommand.Item... items) {
        final WmsInboundReceiptCommand value = new WmsInboundReceiptCommand();
        value.setIdempotentKey(key); value.setItems(List.of(items));
        return value;
    }

    private static WmsInboundReceiptCommand.Item line(final long id, final long received, final long rejected,
            final long damaged) {
        final WmsInboundReceiptCommand.Item value = new WmsInboundReceiptCommand.Item();
        value.setInboundItemId(id); value.setReceivedQty(received); value.setRejectedQty(rejected);
        value.setDamagedQty(damaged); return value;
    }
}
