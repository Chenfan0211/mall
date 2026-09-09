package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.wms.dto.WaveBatchDTO;
import com.mall.api.wms.dto.OutboundRecheckDTO;
import com.mall.api.wms.dto.DeliveryOrderDTO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.api.wms.dto.ReturnHandoverDTO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.api.wms.vo.WmsOutboundQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.security.DataScopeContext;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsWaveBatch;
import com.mall.wms.entity.WmsLoadingOrder;
import com.mall.wms.entity.WmsOutboundOrder;
import com.mall.wms.entity.WmsOutboundRecheck;
import com.mall.wms.entity.WmsPickTask;
import com.mall.wms.entity.WmsDeliveryOrder;
import com.mall.wms.entity.WmsDeliveryStation;
import com.mall.wms.entity.WmsDriverSignRecord;
import com.mall.wms.entity.WmsReturnHandover;
import com.mall.wms.mapper.WmsDeliveryOrderMapper;
import com.mall.wms.mapper.WmsDeliveryStationMapper;
import com.mall.wms.mapper.WmsDriverSignRecordMapper;
import com.mall.wms.mapper.WmsLoadingItemMapper;
import com.mall.wms.mapper.WmsLoadingOrderMapper;
import com.mall.wms.mapper.WmsOperationLogMapper;
import com.mall.wms.mapper.WmsOutboundOrderMapper;
import com.mall.wms.mapper.WmsOutboundRecheckMapper;
import com.mall.wms.mapper.WmsPickItemMapper;
import com.mall.wms.mapper.WmsPickTaskMapper;
import com.mall.wms.mapper.WmsReturnHandoverMapper;
import com.mall.wms.mapper.WmsWaveBatchMapper;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WmsOutboundServiceImplTest {

    @AfterEach
    void clearDataScope() {
        DataScopeContext.clear();
    }

    @Mock
    private WmsWaveBatchMapper waveBatchMapper;

    @Mock
    private WmsPickTaskMapper pickTaskMapper;

    @Mock
    private WmsPickItemMapper pickItemMapper;

    @Mock
    private WmsLoadingOrderMapper loadingOrderMapper;

    @Mock
    private WmsLoadingItemMapper loadingItemMapper;

    @Mock
    private WmsOutboundOrderMapper outboundOrderMapper;

    @Mock
    private WmsOutboundRecheckMapper outboundRecheckMapper;

    @Mock
    private WmsDeliveryOrderMapper deliveryOrderMapper;

    @Mock
    private WmsDeliveryStationMapper deliveryStationMapper;

    @Mock
    private WmsDriverSignRecordMapper driverSignRecordMapper;

    @Mock
    private WmsReturnHandoverMapper returnHandoverMapper;

    @Mock
    private WmsOperationLogMapper operationLogMapper;

    @Mock
    private WmsConvert wmsConvert;

    @Mock
    private WmsSnapshotReadService snapshotReadService;

    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private WmsOutboundServiceImpl wmsOutboundService;

    @Test
    void confirmOutbound_afterStateChange_enqueuesOutboundCompleted() {
        final WmsOutboundOrder outbound = new WmsOutboundOrder();
        outbound.setId(786203L);
        outbound.setOutboundNo("OUT-786203");
        outbound.setLoadingId(786003L);
        outbound.setWarehouseId(50001L);
        outbound.setOutboundQty(12L);
        outbound.setStatus(10L);
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(786003L);
        loading.setStatus(20L);
        when(outboundOrderMapper.selectById(786203L)).thenReturn(outbound);
        when(loadingOrderMapper.selectById(786003L)).thenReturn(loading);

        wmsOutboundService.confirmOutbound(786203L, command(700011L, "OUT-786203-1"));

        final ArgumentCaptor<EventEnvelope> event = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(event.capture());
        assertEquals("OUTBOUND_COMPLETED", event.getValue().getEventType());
    }

    @Test
    void pageWaveBatches_success() {
        final WmsWaveBatch waveBatch = new WmsWaveBatch();
        waveBatch.setId(784001L);
        waveBatch.setWaveNo("WAVE_TEST_WAIT_LOCK");
        final WaveBatchDTO waveBatchDTO = new WaveBatchDTO();
        waveBatchDTO.setId(784001L);
        waveBatchDTO.setWaveNo("WAVE_TEST_WAIT_LOCK");
        final Page<WmsWaveBatch> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(waveBatch));
        when(waveBatchMapper.selectPage(any(), any())).thenReturn(page);
        when(wmsConvert.toWaveBatchDTO(waveBatch)).thenReturn(waveBatchDTO);

        final PageResult<WaveBatchDTO> result = wmsOutboundService.pageWaveBatches(null);

        assertEquals(1L, result.getTotal());
        assertEquals("WAVE_TEST_WAIT_LOCK", result.getList().get(0).getWaveNo());
    }

    @Test
    void getWaveBatch_notFound_throwNotFound() {
        when(waveBatchMapper.selectById(784999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> wmsOutboundService.getWaveBatch(784999L));
    }

    @Test
    void completeLoading_beforeAllPickTasksCompleted_rejected() {
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(786001L);
        loading.setWaveId(785001L);
        loading.setWarehouseId(780001L);
        loading.setStatus(10L);
        when(loadingOrderMapper.selectById(786001L)).thenReturn(loading);
        final WmsPickTask pick = new WmsPickTask();
        pick.setWaveId(785001L);
        pick.setWarehouseId(780001L);
        pick.setStatus(20L);
        when(pickTaskMapper.selectList(any())).thenReturn(List.of(pick));
        final WmsCommandVO command = new WmsCommandVO();
        setAuthenticatedAccount(780101L);
        command.setIdempotentKey("LOAD-786001-1");

        assertThrows(BusinessException.class, () -> wmsOutboundService.completeLoading(786001L, command));
    }

    @Test
    void completeLoading_withoutOutboundRecheck_rejected() {
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(786001L);
        loading.setWaveId(785001L);
        loading.setWarehouseId(780001L);
        loading.setRequiredQty(1L);
        loading.setStatus(10L);
        when(loadingOrderMapper.selectById(786001L)).thenReturn(loading);
        final WmsOutboundOrder outbound = new WmsOutboundOrder();
        outbound.setId(786101L);
        outbound.setLoadingId(786001L);
        when(outboundOrderMapper.selectOne(any())).thenReturn(outbound);
        final WmsPickTask pick = new WmsPickTask();
        pick.setWaveId(785001L);
        pick.setWarehouseId(780001L);
        pick.setStatus(30L);
        when(pickTaskMapper.selectList(any())).thenReturn(List.of(pick));

        assertThrows(BusinessException.class,
                () -> wmsOutboundService.completeLoading(786001L, command(780101L, "LOAD-786001-RECHECK")));
    }

    @Test
    void completePick_overRequiredQuantity_rejected() {
        final WmsPickTask task = new WmsPickTask();
        task.setId(786003L);
        task.setStatus(20L);
        task.setRequiredQty(10L);
        when(pickTaskMapper.selectById(786003L)).thenReturn(task);

        final WmsCommandVO command = command(700009L, "PICK-786003-1");
        command.setActualQty(11L);

        assertThrows(BusinessException.class, () -> wmsOutboundService.completePick(786003L, command));
    }

    @Test
    void completePick_createsPendingRecheckForAssociatedOutbound() {
        final WmsPickTask task = new WmsPickTask();
        task.setId(786003L);
        task.setWaveId(785001L);
        task.setWarehouseId(780001L);
        task.setLineId(781001L);
        task.setRequiredQty(10L);
        task.setStatus(20L);
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(786001L);
        loading.setWaveId(785001L);
        loading.setWarehouseId(780001L);
        loading.setLineId(781001L);
        final WmsOutboundOrder outbound = new WmsOutboundOrder();
        outbound.setId(786101L);
        outbound.setLoadingId(786001L);
        when(pickTaskMapper.selectById(786003L)).thenReturn(task);
        when(loadingOrderMapper.selectList(any())).thenReturn(List.of(loading));
        when(outboundOrderMapper.selectOne(any())).thenReturn(outbound);
        when(outboundRecheckMapper.selectOne(any())).thenReturn(null);

        wmsOutboundService.completePick(786003L, command(780101L, "PICK-786003-RECHECK"));

        final ArgumentCaptor<WmsOutboundRecheck> captor = ArgumentCaptor.forClass(WmsOutboundRecheck.class);
        verify(outboundRecheckMapper).insert(captor.capture());
        assertEquals(786101L, captor.getValue().getOutboundId());
        assertEquals(786003L, captor.getValue().getPickTaskId());
        assertEquals(10L, captor.getValue().getRequiredQty());
        assertEquals(10L, captor.getValue().getStatus());
    }

    @Test
    void completePick_skipsExistingOutboundRecheck() {
        final WmsPickTask task = new WmsPickTask();
        task.setId(786004L);
        task.setWaveId(785001L);
        task.setWarehouseId(780001L);
        task.setLineId(781001L);
        task.setRequiredQty(10L);
        task.setStatus(20L);
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(786001L);
        final WmsOutboundOrder outbound = new WmsOutboundOrder();
        outbound.setId(786101L);
        final WmsOutboundRecheck existing = new WmsOutboundRecheck();
        existing.setId(786201L);
        when(pickTaskMapper.selectById(786004L)).thenReturn(task);
        when(loadingOrderMapper.selectList(any())).thenReturn(List.of(loading));
        when(outboundOrderMapper.selectOne(any())).thenReturn(outbound);
        when(outboundRecheckMapper.selectOne(any())).thenReturn(existing);

        wmsOutboundService.completePick(786004L, command(780101L, "PICK-786004-RECHECK"));

        verify(outboundRecheckMapper, never()).insert(any(WmsOutboundRecheck.class));
    }

    @Test
    void completeRecheck_quantityDifference_marksException() {
        final WmsOutboundRecheck recheck = new WmsOutboundRecheck();
        recheck.setId(786201L);
        recheck.setWarehouseId(780001L);
        recheck.setRequiredQty(10L);
        recheck.setStatus(10L);
        when(outboundRecheckMapper.selectById(786201L)).thenReturn(recheck);
        when(outboundRecheckMapper.selectOne(any())).thenReturn(null);
        final WmsCommandVO command = command(780101L, "RECHECK-786201-1");
        command.setActualQty(9L);

        wmsOutboundService.completeRecheck(786201L, command);

        assertEquals(40L, recheck.getStatus());
        assertEquals(9L, recheck.getCheckedQty());
        verify(outboundRecheckMapper).updateById(recheck);
    }

    @Test
    void completeRecheck_sameIdempotentKey_returnsOriginalResult() {
        final WmsOutboundRecheck recheck = new WmsOutboundRecheck();
        recheck.setId(786202L);
        recheck.setStatus(30L);
        recheck.setIdempotentKey("RECHECK-786202-1");
        final OutboundRecheckDTO dto = new OutboundRecheckDTO();
        dto.setId(786202L);
        when(outboundRecheckMapper.selectById(786202L)).thenReturn(recheck);
        when(outboundRecheckMapper.selectOne(any())).thenReturn(recheck);
        when(wmsConvert.toOutboundRecheckDTO(recheck)).thenReturn(dto);

        assertEquals(dto, wmsOutboundService.completeRecheck(786202L, command(780101L, "RECHECK-786202-1")));
        verify(outboundRecheckMapper, never()).updateById(any(WmsOutboundRecheck.class));
    }

    @Test
    void pageOutboundRechecks_filtersByOutboundAndStatus() {
        final WmsOutboundRecheck recheck = new WmsOutboundRecheck();
        recheck.setId(786202L);
        recheck.setOutboundId(786101L);
        recheck.setStatus(10L);
        final OutboundRecheckDTO dto = new OutboundRecheckDTO();
        dto.setId(786202L);
        final Page<WmsOutboundRecheck> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(recheck));
        when(outboundRecheckMapper.selectPage(any(), any())).thenReturn(page);
        when(wmsConvert.toOutboundRecheckDTO(recheck)).thenReturn(dto);
        final WmsOutboundQueryVO query = new WmsOutboundQueryVO();
        query.setOutboundId(786101L);
        query.setStatus(10L);

        final PageResult<OutboundRecheckDTO> result = wmsOutboundService.pageOutboundRechecks(query);

        assertEquals(1L, result.getTotal());
        assertEquals(786202L, result.getList().get(0).getId());
    }

    @Test
    void getOutboundRecheck_notFound_rejected() {
        when(outboundRecheckMapper.selectById(786299L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> wmsOutboundService.getOutboundRecheck(786299L));
    }

    @Test
    void completeLoading_allOutboundRechecksCompleted_success() {
        final WmsLoadingOrder loading = new WmsLoadingOrder();
        loading.setId(786003L);
        loading.setWaveId(785001L);
        loading.setWarehouseId(780001L);
        loading.setRequiredQty(1L);
        loading.setStatus(10L);
        final WmsPickTask pick = new WmsPickTask();
        pick.setStatus(30L);
        final WmsOutboundOrder outbound = new WmsOutboundOrder();
        outbound.setId(786203L);
        final WmsOutboundRecheck recheck = new WmsOutboundRecheck();
        recheck.setStatus(30L);
        when(loadingOrderMapper.selectById(786003L)).thenReturn(loading);
        when(pickTaskMapper.selectList(any())).thenReturn(List.of(pick));
        when(outboundOrderMapper.selectOne(any())).thenReturn(outbound);
        when(outboundRecheckMapper.selectList(any())).thenReturn(List.of(recheck));

        wmsOutboundService.completeLoading(786003L, command(780101L, "LOAD-786003-1"));

        assertEquals(20L, loading.getStatus());
        verify(loadingOrderMapper).updateById(loading);
    }

    @Test
    void startDelivery_beforeOutboundConfirmed_rejected() {
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786001L);
        delivery.setDriverAccountId(700011L);
        delivery.setStatus(10L);
        when(deliveryOrderMapper.selectById(786001L)).thenReturn(delivery);
        final WmsCommandVO command = command(700011L, "START-786001-1");

        assertThrows(BusinessException.class, () -> wmsOutboundService.startDelivery(786001L, command));
    }

    @Test
    void startDelivery_isIdempotent_whenAlreadyRunning() {
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786002L);
        delivery.setDriverAccountId(700011L);
        delivery.setStatus(20L);
        final DeliveryOrderDTO dto = new DeliveryOrderDTO();
        dto.setId(786002L);
        when(deliveryOrderMapper.selectById(786002L)).thenReturn(delivery);
        when(wmsConvert.toDeliveryOrderDTO(delivery)).thenReturn(dto);

        assertEquals(dto, wmsOutboundService.startDelivery(786002L, command(700011L, "START-786002-1")));
    }

    @Test
    void startDelivery_rejectsDifferentDriver_evenWhenAlreadyRunning() {
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786002L);
        delivery.setDriverAccountId(700011L);
        delivery.setStatus(20L);
        when(deliveryOrderMapper.selectById(786002L)).thenReturn(delivery);

        assertThrows(BusinessException.class,
                () -> wmsOutboundService.startDelivery(786002L, command(700099L, "START-786002-2")));
    }

    @Test
    void arriveStation_requires_runningDelivery() {
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786001L);
        delivery.setStatus(10L);
        final WmsDeliveryStation station = new WmsDeliveryStation();
        station.setId(786101L);
        station.setDeliveryId(786001L);
        station.setStatus(10L);
        when(deliveryStationMapper.selectById(786101L)).thenReturn(station);
        when(deliveryOrderMapper.selectById(786001L)).thenReturn(delivery);

        assertThrows(BusinessException.class,
                () -> wmsOutboundService.arriveStation(786101L, command(700011L, "ARRIVE-786101-1")));
    }

    @Test
    void arriveStation_runningDelivery_recordsDriverSign() {
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786002L);
        delivery.setWarehouseId(50001L);
        delivery.setDriverAccountId(700011L);
        delivery.setStatus(20L);
        final WmsDeliveryStation station = new WmsDeliveryStation();
        station.setId(786102L);
        station.setDeliveryId(786002L);
        station.setStationId(720001L);
        station.setStatus(10L);
        final DeliveryStationDTO dto = new DeliveryStationDTO();
        dto.setId(786102L);
        dto.setStatus(20L);
        when(deliveryStationMapper.selectById(786102L)).thenReturn(station);
        when(deliveryOrderMapper.selectById(786002L)).thenReturn(delivery);
        when(driverSignRecordMapper.selectOne(any())).thenReturn(null);
        when(wmsConvert.toDeliveryStationDTO(station)).thenReturn(dto);

        final DeliveryStationDTO result = wmsOutboundService.arriveStation(786102L,
                command(700011L, "ARRIVE-786102-1"));

        assertEquals(20L, station.getStatus());
        assertEquals(20L, result.getStatus());
        verify(driverSignRecordMapper).insert(any(WmsDriverSignRecord.class));
    }

    @Test
    void arriveStation_rejectsDifferentDriver_evenWhenAlreadyArrived() {
        final WmsDeliveryStation station = new WmsDeliveryStation();
        station.setId(786102L);
        station.setDeliveryId(786002L);
        station.setStationId(720001L);
        station.setStatus(20L);
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786002L);
        delivery.setDriverAccountId(700011L);
        delivery.setStatus(20L);
        when(deliveryStationMapper.selectById(786102L)).thenReturn(station);
        when(deliveryOrderMapper.selectById(786002L)).thenReturn(delivery);

        assertThrows(BusinessException.class,
                () -> wmsOutboundService.arriveStation(786102L, command(700099L, "ARRIVE-786102-2")));
    }

    @Test
    void confirmReturnHandover_beforeStationArrival_rejected() {
        final WmsReturnHandover handover = new WmsReturnHandover();
        handover.setId(789001L);
        handover.setDeliveryId(786002L);
        handover.setStationId(720001L);
        handover.setDriverAccountId(700011L);
        handover.setStatus(10L);
        when(returnHandoverMapper.selectById(789001L)).thenReturn(handover);
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786002L);
        delivery.setStatus(20L);
        when(deliveryOrderMapper.selectById(786002L)).thenReturn(delivery);
        final WmsDeliveryStation station = new WmsDeliveryStation();
        station.setStatus(10L);
        when(deliveryStationMapper.selectOne(any())).thenReturn(station);

        assertThrows(BusinessException.class,
                () -> wmsOutboundService.confirmReturnHandover(789001L, command(700011L, "RETURN-789001-1")));
    }

    @Test
    void confirmReturnHandover_updatesStatusAndIsIdempotent() {
        final WmsReturnHandover handover = new WmsReturnHandover();
        handover.setId(789002L);
        handover.setReturnNo("RET-789002");
        handover.setDeliveryId(786002L);
        handover.setStationId(720001L);
        handover.setWarehouseId(50001L);
        handover.setDriverAccountId(700011L);
        handover.setStatus(10L);
        when(returnHandoverMapper.selectById(789002L)).thenReturn(handover);
        final WmsDeliveryOrder delivery = new WmsDeliveryOrder();
        delivery.setId(786002L);
        delivery.setStatus(20L);
        when(deliveryOrderMapper.selectById(786002L)).thenReturn(delivery);
        final WmsDeliveryStation station = new WmsDeliveryStation();
        station.setStatus(20L);
        when(deliveryStationMapper.selectOne(any())).thenReturn(station);
        when(returnHandoverMapper.updateById(handover)).thenReturn(1);
        final ReturnHandoverDTO dto = new ReturnHandoverDTO();
        when(wmsConvert.toReturnHandoverDTO(handover)).thenReturn(dto);

        assertEquals(dto, wmsOutboundService.confirmReturnHandover(789002L,
                command(700011L, "RETURN-789002-1")));
        assertEquals(20L, handover.getStatus());
        verify(returnHandoverMapper).updateById(handover);

        assertEquals(dto, wmsOutboundService.confirmReturnHandover(789002L,
                command(700011L, "RETURN-789002-1")));
    }

    private WmsCommandVO command(final Long accountId, final String idempotentKey) {
        setAuthenticatedAccount(accountId);
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(idempotentKey);
        return command;
    }

    private void setAuthenticatedAccount(final Long accountId) {
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setAccountId(accountId);
        DataScopeContext.set(scope);
    }
}
