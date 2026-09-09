package com.mall.wms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.wms.dto.InboundOrderDTO;
import com.mall.api.wms.dto.PutawayTaskDTO;
import com.mall.api.wms.vo.WmsInboundQueryVO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.security.DataScopeContext;
import com.mall.wms.convert.WmsConvert;
import com.mall.wms.entity.WmsInboundOrder;
import com.mall.wms.entity.WmsPutawayTask;
import com.mall.wms.mapper.WmsOperationLogMapper;
import com.mall.wms.mapper.WmsInboundItemMapper;
import com.mall.wms.mapper.WmsInboundOrderMapper;
import com.mall.wms.mapper.WmsPutawayTaskMapper;
import com.mall.wms.mapper.WmsQualityFileMapper;
import com.mall.wms.mapper.WmsReceiveRecordMapper;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WmsInboundServiceImplTest {

    @AfterEach
    void clearDataScope() {
        DataScopeContext.clear();
    }

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        final MapperBuilderAssistant assistant = new MapperBuilderAssistant(new Configuration(), "");
        assistant.setCurrentNamespace(WmsInboundOrderMapper.class.getName());
        TableInfoHelper.initTableInfo(assistant, WmsInboundOrder.class);
    }

    @Mock
    private WmsInboundOrderMapper inboundOrderMapper;

    @Mock
    private WmsInboundItemMapper inboundItemMapper;

    @Mock
    private WmsReceiveRecordMapper receiveRecordMapper;

    @Mock
    private WmsQualityFileMapper qualityFileMapper;

    @Mock
    private WmsPutawayTaskMapper putawayTaskMapper;

    @Mock
    private WmsOperationLogMapper operationLogMapper;

    @Mock
    private OutboxPublisher outboxPublisher;

    @Mock
    private WmsConvert wmsConvert;

    @Mock
    private WmsSnapshotReadService snapshotReadService;

    @InjectMocks
    private WmsInboundServiceImpl wmsInboundService;

    @Test
    void pageInboundOrders_success() {
        final WmsInboundOrder inboundOrder = new WmsInboundOrder();
        inboundOrder.setId(781001L);
        inboundOrder.setInboundNo("INB_TEST_WAIT_ARRIVAL");
        final InboundOrderDTO inboundOrderDTO = new InboundOrderDTO();
        inboundOrderDTO.setId(781001L);
        inboundOrderDTO.setInboundNo("INB_TEST_WAIT_ARRIVAL");
        final Page<WmsInboundOrder> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(inboundOrder));
        when(inboundOrderMapper.selectPage(any(), any())).thenReturn(page);
        when(wmsConvert.toInboundOrderDTO(inboundOrder)).thenReturn(inboundOrderDTO);
        when(snapshotReadService.attach(any(), any(PageResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));

        final PageResult<InboundOrderDTO> result = wmsInboundService.pageInboundOrders(null);

        assertEquals(1L, result.getTotal());
        assertEquals("INB_TEST_WAIT_ARRIVAL", result.getList().get(0).getInboundNo());
    }

    @Test
    void pageInboundOrders_createDate_filterByCreateTimeRange() {
        final Page<WmsInboundOrder> page = Page.of(1L, 20L);
        page.setTotal(0L);
        page.setRecords(List.of());
        when(inboundOrderMapper.selectPage(any(), any())).thenReturn(page);
        when(snapshotReadService.attach(any(), any(PageResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));
        final WmsInboundQueryVO query = new WmsInboundQueryVO();
        query.setCreateDate(LocalDate.of(2026, 7, 2));
        @SuppressWarnings({ "unchecked", "rawtypes" })
        final ArgumentCaptor<Wrapper<WmsInboundOrder>> wrapperCaptor = ArgumentCaptor.forClass((Class) Wrapper.class);

        wmsInboundService.pageInboundOrders(query);

        verify(inboundOrderMapper).selectPage(any(), wrapperCaptor.capture());
        final String sqlSegment = wrapperCaptor.getValue().getSqlSegment();
        assertTrue(sqlSegment.contains("create_time >= #{ew.paramNameValuePairs."));
        assertTrue(sqlSegment.contains("create_time < #{ew.paramNameValuePairs."));
    }

    @Test
    void getInboundOrder_notFound_throwNotFound() {
        when(inboundOrderMapper.selectById(781999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> wmsInboundService.getInboundOrder(781999L));
    }

    @Test
    void confirmPutaway_requiresReceivedInbound() {
        final WmsPutawayTask task = new WmsPutawayTask();
        task.setId(782001L);
        task.setInboundId(781001L);
        task.setStatus(10L);
        when(putawayTaskMapper.selectById(782001L)).thenReturn(task);
        final WmsInboundOrder inbound = new WmsInboundOrder();
        inbound.setId(781001L);
        inbound.setStatus(20L);
        when(inboundOrderMapper.selectById(781001L)).thenReturn(inbound);

        assertThrows(BusinessException.class,
                () -> wmsInboundService.confirmPutaway(782001L, command("PUT-782001-1")));
    }

    @Test
    void confirmPutaway_completesTask() {
        final WmsPutawayTask task = new WmsPutawayTask();
        task.setId(782001L);
        task.setPutawayNo("PUT-782001");
        task.setInboundId(781004L);
        task.setWarehouseId(50001L);
        task.setPutawayQty(10L);
        task.setStatus(10L);
        when(putawayTaskMapper.selectById(782001L)).thenReturn(task);
        final WmsInboundOrder inbound = new WmsInboundOrder();
        inbound.setId(781004L);
        inbound.setStatus(40L);
        when(inboundOrderMapper.selectById(781004L)).thenReturn(inbound);
        when(putawayTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(putawayTaskMapper.updateById(task)).thenReturn(1);
        when(inboundOrderMapper.updateById(inbound)).thenReturn(1);
        when(wmsConvert.toPutawayTaskDTO(task)).thenReturn(new PutawayTaskDTO());

        final PutawayTaskDTO result = wmsInboundService.confirmPutaway(782001L, command("PUT-782001-1"));

        assertEquals(30L, task.getStatus());
        assertEquals(10L, task.getActualQty());
        assertEquals(60L, inbound.getStatus());
        verify(putawayTaskMapper).updateById(task);
        assertNotNull(result);
    }

    private WmsCommandVO command(final String key) {
        final DataScopeContext.DataScope scope = new DataScopeContext.DataScope();
        scope.setAccountId(700008L);
        DataScopeContext.set(scope);
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(key);
        return command;
    }
}
