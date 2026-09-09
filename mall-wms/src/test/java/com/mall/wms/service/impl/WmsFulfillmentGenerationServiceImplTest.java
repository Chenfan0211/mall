package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.wms.entity.WmsDeliveryOrder;
import com.mall.wms.entity.WmsDeliveryStation;
import com.mall.wms.entity.WmsLine;
import com.mall.wms.entity.WmsLineStation;
import com.mall.wms.entity.WmsLoadingItem;
import com.mall.wms.entity.WmsLoadingOrder;
import com.mall.wms.entity.WmsOutboundOrder;
import com.mall.wms.entity.WmsPickItem;
import com.mall.wms.entity.WmsPickTask;
import com.mall.wms.entity.WmsWaveBatch;
import com.mall.wms.mapper.WmsDeliveryOrderMapper;
import com.mall.wms.mapper.WmsDeliveryStationMapper;
import com.mall.wms.mapper.WmsLineMapper;
import com.mall.wms.mapper.WmsLineStationMapper;
import com.mall.wms.mapper.WmsLoadingItemMapper;
import com.mall.wms.mapper.WmsLoadingOrderMapper;
import com.mall.wms.mapper.WmsOutboundOrderMapper;
import com.mall.wms.mapper.WmsPickItemMapper;
import com.mall.wms.mapper.WmsPickTaskMapper;
import com.mall.wms.mapper.WmsWaveBatchMapper;
import com.mall.wms.service.WmsFulfillmentGenerationService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WmsFulfillmentGenerationServiceImplTest {

    @Mock private WmsLineMapper lineMapper;
    @Mock private WmsLineStationMapper lineStationMapper;
    @Mock private WmsWaveBatchMapper waveMapper;
    @Mock private WmsPickTaskMapper pickMapper;
    @Mock private WmsPickItemMapper pickItemMapper;
    @Mock private WmsLoadingOrderMapper loadingMapper;
    @Mock private WmsLoadingItemMapper loadingItemMapper;
    @Mock private WmsOutboundOrderMapper outboundMapper;
    @Mock private WmsDeliveryOrderMapper deliveryMapper;
    @Mock private WmsDeliveryStationMapper deliveryStationMapper;
    @Mock private OutboxPublisher outboxPublisher;

    @Test
    void generateCreatesWavePickAndLoadingDocumentsFromCutoffSnapshot() {
        final WmsLine line = new WmsLine();
        line.setId(783001L);
        line.setWarehouseId(780001L);
        line.setDefaultDriverAccountId(700011L);
        line.setStatus(1L);
        final WmsLineStation lineStation = new WmsLineStation();
        lineStation.setLineId(783001L);
        lineStation.setStationId(720001L);
        lineStation.setDeliverySort(1L);
        lineStation.setStatus(1L);
        when(waveMapper.selectOne(any())).thenReturn(null);
        when(lineMapper.selectList(any())).thenReturn(List.of(line));
        when(lineStationMapper.selectList(any())).thenReturn(List.of(lineStation));
        final WmsFulfillmentGenerationServiceImpl service = new WmsFulfillmentGenerationServiceImpl(
                lineMapper, lineStationMapper, waveMapper, pickMapper, pickItemMapper, loadingMapper,
                loadingItemMapper, outboundMapper, deliveryMapper, deliveryStationMapper, outboxPublisher);
        final WmsFulfillmentGenerationService.Command command = new WmsFulfillmentGenerationService.Command(
                755001L, "PERIOD_1", 1L, 780001L, LocalDate.of(2026, 9, 3), 6L,
                List.of(new WmsFulfillmentGenerationService.OrderItem(
                        761001L, 762001L, 720001L, 751001L, 6L)));

        assertEquals(1, service.generate(command, "PERIOD_1"));

        final ArgumentCaptor<WmsWaveBatch> wave = ArgumentCaptor.forClass(WmsWaveBatch.class);
        org.mockito.Mockito.verify(waveMapper).insert(wave.capture());
        assertEquals("WAVE_SYS_PERIOD_1_780001", wave.getValue().getWaveNo());
        assertEquals(6L, wave.getValue().getRequiredQty());
        final ArgumentCaptor<WmsPickTask> pick = ArgumentCaptor.forClass(WmsPickTask.class);
        org.mockito.Mockito.verify(pickMapper).insert(pick.capture());
        assertEquals(wave.getValue().getId(), pick.getValue().getWaveId());
        final ArgumentCaptor<WmsLoadingOrder> loading = ArgumentCaptor.forClass(WmsLoadingOrder.class);
        org.mockito.Mockito.verify(loadingMapper).insert(loading.capture());
        assertEquals(wave.getValue().getId(), loading.getValue().getWaveId());
        verify(pickItemMapper).insert(any(WmsPickItem.class));
        verify(loadingItemMapper).insert(any(WmsLoadingItem.class));
        verify(outboundMapper).insert(any(WmsOutboundOrder.class));
        verify(deliveryMapper).insert(any(WmsDeliveryOrder.class));
        verify(deliveryStationMapper).insert(any(WmsDeliveryStation.class));
        final ArgumentCaptor<EventEnvelope> bindingEvent = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(bindingEvent.capture());
        assertEquals("ORDER_ITEM_DELIVERY_BOUND", bindingEvent.getValue().getEventType());
        @SuppressWarnings("unchecked")
        final java.util.Map<String, Object> payload =
                (java.util.Map<String, Object>) bindingEvent.getValue().getPayload();
        @SuppressWarnings("unchecked")
        final List<java.util.Map<String, Object>> bindings =
                (List<java.util.Map<String, Object>>) payload.get("bindings");
        assertEquals(762001L, bindings.get(0).get("orderItemId"));
        assertEquals(720001L, bindings.get(0).get("stationId"));
    }
}
