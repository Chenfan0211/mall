package com.mall.sale.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.sale.dto.PeriodSnapshotDTO;
import com.mall.api.sale.dto.PublishPeriodDTO;
import com.mall.api.sale.vo.PublishPeriodQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.sale.convert.SaleConvert;
import com.mall.sale.entity.SalePeriodSnapshot;
import com.mall.sale.entity.SalePublishPeriod;
import com.mall.sale.mapper.SalePeriodSnapshotMapper;
import com.mall.sale.mapper.SalePublishPeriodMapper;
import com.mall.sale.mapper.SalePublishSkuMapper;
import com.mall.sale.entity.SalePublishSku;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.event.EventEnvelope;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PublishPeriodServiceImplTest {

    @Mock
    private SalePublishPeriodMapper publishPeriodMapper;

    @Mock
    private SalePeriodSnapshotMapper periodSnapshotMapper;

    @Mock
    private SalePublishSkuMapper publishSkuMapper;

    @Mock
    private OutboxPublisher outboxPublisher;

    @Mock
    private SaleConvert saleConvert;

    @InjectMocks
    private PublishPeriodServiceImpl publishPeriodService;

    @Test
    void pagePeriods_success() {
        final PublishPeriodQueryVO query = new PublishPeriodQueryVO();
        query.setStatus(20L);
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(755002L);
        period.setPeriodName("测试已发布团期");
        final PublishPeriodDTO periodDTO = new PublishPeriodDTO();
        periodDTO.setId(755002L);
        periodDTO.setPeriodName("测试已发布团期");
        final Page<SalePublishPeriod> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(period));
        when(publishPeriodMapper.selectPage(any(), any())).thenReturn(page);
        when(saleConvert.toPublishPeriodDTO(period)).thenReturn(periodDTO);

        final PageResult<PublishPeriodDTO> result = publishPeriodService.pagePeriods(query);

        assertEquals(1L, result.getTotal());
        assertEquals("测试已发布团期", result.getList().get(0).getPeriodName());
    }

    @Test
    void getPeriod_notFound_throwNotFound() {
        when(publishPeriodMapper.selectById(755999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> publishPeriodService.getPeriod(755999L));
    }

    @Test
    void listSnapshots_success() {
        final SalePeriodSnapshot snapshot = new SalePeriodSnapshot();
        snapshot.setId(756201L);
        snapshot.setSnapshotNode(1L);
        final PeriodSnapshotDTO snapshotDTO = new PeriodSnapshotDTO();
        snapshotDTO.setId(756201L);
        snapshotDTO.setSnapshotNode(1L);
        when(periodSnapshotMapper.selectList(any())).thenReturn(List.of(snapshot));
        when(saleConvert.toPeriodSnapshotDTO(snapshot)).thenReturn(snapshotDTO);

        final List<PeriodSnapshotDTO> result = publishPeriodService.listSnapshots(755002L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getSnapshotNode());
    }

    @Test
    void closePublishedPeriodConditionallyUpdatesAndPublishesStableSnapshot() {
        final SalePublishPeriod period = new SalePublishPeriod();
        period.setId(755002L);
        period.setPeriodNo("PERIOD_1");
        period.setWarehouseId(780001L);
        period.setStockMode(2L);
        period.setStatus(20L);
        period.setActualCutoffTime(java.time.LocalDateTime.now().minusMinutes(1));
        final SalePublishSku sku = new SalePublishSku();
        sku.setId(756001L);
        sku.setPeriodId(755002L);
        sku.setProductId(750001L);
        sku.setSkuId(751001L);
        sku.setSupplierId(770001L);
        sku.setSoldQty(3L);
        sku.setLockedQty(1L);
        sku.setStatus(1L);
        when(publishPeriodMapper.selectByPeriodNoForUpdate("PERIOD_1")).thenReturn(period);
        when(publishPeriodMapper.closePublishedPeriod(any(), any())).thenReturn(1);
        when(publishSkuMapper.selectList(any())).thenReturn(List.of(sku));

        assertEquals(1, publishPeriodService.closePeriod("PERIOD_1", "JOB-CLOSE-PERIOD-1"));

        final org.mockito.ArgumentCaptor<EventEnvelope> event =
                org.mockito.ArgumentCaptor.forClass(EventEnvelope.class);
        org.mockito.Mockito.verify(outboxPublisher).enqueue(event.capture());
        assertEquals("SALE_PERIOD_CLOSED", event.getValue().getEventType());
        assertEquals("PERIOD_1", event.getValue().getBizKey());
        final java.util.Map<?, ?> payload = (java.util.Map<?, ?>) event.getValue().getPayload();
        assertEquals(755002L, payload.get("periodId"));
        org.junit.jupiter.api.Assertions.assertNotNull(payload.get("cutoffAt"));
        assertEquals(1, ((java.util.List<?>) payload.get("items")).size());
    }
}
