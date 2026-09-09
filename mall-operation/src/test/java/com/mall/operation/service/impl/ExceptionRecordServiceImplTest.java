package com.mall.operation.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.operation.vo.ExceptionRecordQueryVO;
import com.mall.api.station.vo.StationExceptionSubmitVO;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.event.EventEnvelope;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import com.mall.operation.convert.OperationConvert;
import com.mall.operation.entity.OpExceptionItem;
import com.mall.operation.entity.OpExceptionRecord;
import com.mall.operation.mapper.OpExceptionItemMapper;
import com.mall.operation.mapper.OpExceptionRecordMapper;
import com.mall.operation.service.TradeOrderItemSnapshotGateway;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.mockito.ArgumentCaptor;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class ExceptionRecordServiceImplTest {

    @Mock
    private OpExceptionRecordMapper exceptionRecordMapper;

    @Mock
    private OpExceptionItemMapper exceptionItemMapper;

    @Mock
    private TradeOrderItemSnapshotGateway orderItemGateway;

    @Mock
    private OutboxPublisher outboxPublisher;

    @Mock
    private OperationConvert operationConvert;

    @InjectMocks
    private ExceptionRecordServiceImpl exceptionRecordService;

    @BeforeEach
    void authenticateStation() {
        final MallLoginUser principal = new MallLoginUser(700012L, "station-a", "role-workbench-h5",
                4L, 720001L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null,
                        List.of(new SimpleGrantedAuthority("station:exception:report"))));
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setStationIds(Set.of(720001L));
        DataScopeContext.set(scope);
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
        DataScopeContext.clear();
    }

    @Test
    void pageExceptionRecords_success() {
        final ExceptionRecordQueryVO query = new ExceptionRecordQueryVO();
        query.setStatus(10L);
        final OpExceptionRecord record = new OpExceptionRecord();
        record.setId(791101L);
        record.setTitle("拣货差异待处理");
        final Page<OpExceptionRecord> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(record));
        final ExceptionRecordDTO dto = new ExceptionRecordDTO();
        dto.setId(791101L);
        dto.setTitle("拣货差异待处理");
        when(exceptionRecordMapper.selectPage(any(), any())).thenReturn(page);
        when(operationConvert.toExceptionRecordDTO(record)).thenReturn(dto);

        final PageResult<ExceptionRecordDTO> result = exceptionRecordService.pageExceptionRecords(query);

        assertEquals(1L, result.getTotal());
        assertEquals("拣货差异待处理", result.getList().get(0).getTitle());
    }

    @Test
    void getExceptionRecord_notFound_throwNotFound() {
        when(exceptionRecordMapper.selectById(791999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> exceptionRecordService.getExceptionRecord(791999L));
    }

    @Test
    void reportStationException_derivesOwnershipAndWritesDetailAndOutbox() {
        final StationExceptionSubmitVO command = command("EX-762005-1");
        final OrderItemDTO item = new OrderItemDTO();
        item.setId(762005L);
        item.setOrderId(761005L);
        item.setOrderNo("ORD-761005");
        item.setOrderItemNo("ITEM-762005");
        item.setStationId(720001L);
        item.setCityId(440100L);
        item.setDeliveryStationId(786102L);
        item.setProductId(751001L);
        item.setSkuId(752001L);
        item.setProductName("赣南鲜橙");
        item.setSkuName("3kg");
        item.setQty(3L);
        item.setPickedQty(0L);
        item.setRefundedQty(0L);
        item.setFulfillStatus(60L);
        when(orderItemGateway.getOrderItem(762005L)).thenReturn(item);
        when(exceptionItemMapper.selectByOrderItemForUpdate(720001L, 762005L)).thenReturn(List.of());
        final ExceptionRecordDTO dto = new ExceptionRecordDTO();
        dto.setExceptionNo("EX-RESULT");
        when(operationConvert.toExceptionRecordDTO(any())).thenReturn(dto);

        final ExceptionRecordDTO result = exceptionRecordService.reportStationException(command);

        assertEquals("EX-RESULT", result.getExceptionNo());
        verify(exceptionRecordMapper).insert(any(OpExceptionRecord.class));
        verify(exceptionItemMapper).insert(any(OpExceptionItem.class));
        final ArgumentCaptor<EventEnvelope> events = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher, times(2)).enqueue(events.capture());
        assertEquals(List.of("STATION_EXCEPTION_REPORTED", "OPERATION_AUDIT"),
                events.getAllValues().stream().map(EventEnvelope::getEventType).toList());
    }

    @Test
    void reportStationException_rejectsCrossStationItem() {
        final OrderItemDTO item = new OrderItemDTO();
        item.setId(762005L);
        item.setStationId(720002L);
        item.setDeliveryStationId(786102L);
        item.setQty(3L);
        item.setFulfillStatus(60L);
        when(orderItemGateway.getOrderItem(762005L)).thenReturn(item);

        assertThrows(BusinessException.class,
                () -> exceptionRecordService.reportStationException(command("EX-CROSS-STATION")));
    }

    private StationExceptionSubmitVO command(final String key) {
        final StationExceptionSubmitVO command = new StationExceptionSubmitVO();
        command.setOrderItemId(762005L);
        command.setQty(1L);
        command.setExceptionType("SHORTAGE");
        command.setReason("到货盒内少一件");
        command.setIdempotentKey(key);
        return command;
    }
}
