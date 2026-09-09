package com.mall.station.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.operation.command.OperationExceptionCommand;
import com.mall.api.station.dto.StationWorkbenchDTO;
import com.mall.api.station.vo.StationExceptionSubmitVO;
import com.mall.api.station.vo.StationPickupConfirmVO;
import com.mall.api.station.vo.StationWorkbenchQueryVO;
import com.mall.api.trade.dto.OrderDTO;
import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.security.DataScopeContext;
import com.mall.common.security.MallLoginUser;
import com.mall.station.convert.StationConvert;
import com.mall.station.entity.FinAccount;
import com.mall.station.entity.FinCommissionDetail;
import com.mall.station.entity.OpExceptionRecord;
import com.mall.station.entity.OrdOrder;
import com.mall.station.mapper.FinAccountMapper;
import com.mall.station.mapper.FinCommissionDetailMapper;
import com.mall.station.mapper.MsgRecordMapper;
import com.mall.station.mapper.OpExceptionRecordMapper;
import com.mall.station.mapper.OrdOrderItemMapper;
import com.mall.station.mapper.OrdOrderMapper;
import com.mall.station.mapper.UsrStationLeaderMapper;
import com.mall.station.mapper.WmsDeliveryOrderMapper;
import com.mall.station.mapper.WmsDeliveryStationMapper;
import com.mall.station.mapper.WmsReturnHandoverMapper;
import com.mall.station.service.TradeDeliveryConfirmationGateway;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class StationOrderServiceImplTest {

    @Mock private OrdOrderMapper orderMapper;
    @Mock private OrdOrderItemMapper orderItemMapper;
    @Mock private TradeDeliveryConfirmationGateway deliveryConfirmationGateway;
    @Mock private WmsDeliveryOrderMapper deliveryOrderMapper;
    @Mock private WmsDeliveryStationMapper deliveryStationMapper;
    @Mock private WmsReturnHandoverMapper returnHandoverMapper;
    @Mock private OpExceptionRecordMapper exceptionRecordMapper;
    @Mock private OperationExceptionCommand operationExceptionCommand;
    @Mock private FinAccountMapper accountMapper;
    @Mock private FinCommissionDetailMapper commissionDetailMapper;
    @Mock private MsgRecordMapper msgRecordMapper;
    @Mock private UsrStationLeaderMapper stationLeaderMapper;
    @Mock private StationConvert stationConvert;

    @InjectMocks private StationOrderServiceImpl stationOrderService;

    @BeforeEach
    void authenticateOperator() {
        final MallLoginUser operator = new MallLoginUser(700012L, "station-operator", "role-workbench-h5",
                4L, 720001L);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(operator, null, List.of()));
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setStationIds(Set.of(720001L));
        DataScopeContext.set(scope);
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
        DataScopeContext.clear();
    }

    @Test
    void pageOrders_success() {
        final OrdOrder order = new OrdOrder();
        order.setId(761005L);
        order.setOrderNo("ORD_TEST_WAIT_PICKUP");
        final OrderDTO orderDTO = new OrderDTO();
        orderDTO.setId(761005L);
        final Page<OrdOrder> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(order));
        when(orderMapper.selectPage(any(), any())).thenReturn(page);
        when(stationConvert.toOrderDTO(order)).thenReturn(orderDTO);

        assertEquals(1L, stationOrderService.pageOrders(null).getTotal());
    }

    @Test
    void getOrder_notFound_throwNotFound() {
        when(orderMapper.selectById(761999L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> stationOrderService.getOrder(761999L));
    }

    @Test
    void getWorkbench_success() {
        final StationWorkbenchQueryVO query = new StationWorkbenchQueryVO();
        query.setStationId(720001L);
        final FinAccount account = new FinAccount();
        account.setAvailableAmount(new BigDecimal("800.0000"));
        account.setFrozenAmount(new BigDecimal("100.0000"));
        final FinCommissionDetail commission = new FinCommissionDetail();
        commission.setCommissionAmount(new BigDecimal("2.0000"));
        when(orderItemMapper.selectCount(any())).thenReturn(5L, 3L, 2L);
        when(deliveryOrderMapper.selectList(any())).thenReturn(List.of());
        when(exceptionRecordMapper.selectCount(any())).thenReturn(1L);
        when(msgRecordMapper.selectCount(any())).thenReturn(4L);
        when(accountMapper.selectList(any())).thenReturn(List.of(account));
        when(commissionDetailMapper.selectList(any())).thenReturn(List.of(commission));

        final StationWorkbenchDTO result = stationOrderService.getWorkbench(query);

        assertEquals(5L, result.getTodayOrderCount());
        assertEquals(new BigDecimal("800.0000"), result.getAvailableAmount());
    }

    @Test
    void pickupDelegatesToTradeWithTrustedOperatorAndScope() {
        final StationPickupConfirmVO request = new StationPickupConfirmVO();
        request.setDeliveryStationId(786103L);
        request.setPickedQty(1L);
        request.setIdempotentKey("PICKUP-762006-1");
        final OrderDeliveryConfirmResultDTO response = new OrderDeliveryConfirmResultDTO();
        response.setOrderId(761005L);
        response.setOrderItemId(762006L);
        response.setPickedQty(1L);
        response.setOrderItemFulfillStatus(70L);
        when(deliveryConfirmationGateway.confirm(any(), eq(700012L))).thenReturn(response);

        stationOrderService.confirmPickup(761005L, 762006L, request);

        final ArgumentCaptor<OrderDeliveryConfirmCommandVO> command =
                ArgumentCaptor.forClass(OrderDeliveryConfirmCommandVO.class);
        verify(deliveryConfirmationGateway).confirm(command.capture(), eq(700012L));
        assertEquals(Set.of(720001L), command.getValue().getOperatorContext().getStationIds());
        assertEquals(OrderDeliveryConfirmCommandVO.SOURCE_STATION, command.getValue().getSourceType());
    }

    @Test
    void pickupWithoutStableBusinessKeyIsRejectedBeforeRemoteCall() {
        assertThrows(BusinessException.class,
                () -> stationOrderService.confirmPickup(761005L, 762006L, new StationPickupConfirmVO()));
    }

    @Test
    void submitException_validItems_success() {
        final StationExceptionSubmitVO request = new StationExceptionSubmitVO();
        request.setOrderItemId(762005L);
        request.setQty(1L);
        request.setExceptionType("SHORTAGE");
        request.setReason("到货少件");
        request.setIdempotentKey("EX-762005-1");
        final ExceptionRecordDTO dto = new ExceptionRecordDTO();
        dto.setTitle("页面覆盖赣南鲜橙 少件1件");
        when(operationExceptionCommand.reportStationException(request)).thenReturn(dto);

        assertEquals(dto, stationOrderService.submitException(request));
        verify(operationExceptionCommand).reportStationException(request);
    }
}
