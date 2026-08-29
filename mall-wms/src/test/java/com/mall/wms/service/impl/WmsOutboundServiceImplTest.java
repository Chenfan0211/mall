package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.wms.dto.WaveBatchDTO;
import com.mall.api.wms.dto.DeliveryOrderDTO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.api.wms.dto.ReturnHandoverDTO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsWaveBatch;
import com.mall.wms.entity.WmsLoadingOrder;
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
import com.mall.wms.mapper.WmsPickItemMapper;
import com.mall.wms.mapper.WmsPickTaskMapper;
import com.mall.wms.mapper.WmsReturnHandoverMapper;
import com.mall.wms.mapper.WmsWaveBatchMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WmsOutboundServiceImplTest {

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

    @InjectMocks
    private WmsOutboundServiceImpl wmsOutboundService;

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
        command.setAccountId(780101L);
        command.setIdempotentKey("LOAD-786001-1");

        assertThrows(BusinessException.class, () -> wmsOutboundService.completeLoading(786001L, command));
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
        final WmsCommandVO command = new WmsCommandVO();
        command.setAccountId(accountId);
        command.setIdempotentKey(idempotentKey);
        return command;
    }
}
