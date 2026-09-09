package com.mall.payment.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.RefundTradeQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.payment.convert.PaymentConvert;
import com.mall.payment.entity.PayRefundTrade;
import com.mall.payment.mapper.PayRefundTradeMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.apache.ibatis.builder.MapperBuilderAssistant;

@ExtendWith(MockitoExtension.class)
class RefundTradeServiceImplTest {

    @Mock
    private PayRefundTradeMapper refundTradeMapper;

    @Mock
    private PaymentConvert paymentConvert;

    @InjectMocks
    private RefundTradeServiceImpl refundTradeService;

    @Test
    void pageRefunds_success() {
        final PayRefundTrade refund = new PayRefundTrade();
        refund.setId(766001L);
        refund.setRefundNo("RF_TEST_WAIT");
        final RefundTradeDTO refundDTO = new RefundTradeDTO();
        refundDTO.setId(766001L);
        refundDTO.setRefundNo("RF_TEST_WAIT");
        final Page<PayRefundTrade> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(refund));
        when(refundTradeMapper.selectPage(any(), any())).thenReturn(page);
        when(paymentConvert.toRefundTradeDTO(refund)).thenReturn(refundDTO);

        final PageResult<RefundTradeDTO> result = refundTradeService.pageRefunds(null);

        assertEquals(1L, result.getTotal());
        assertEquals("RF_TEST_WAIT", result.getList().get(0).getRefundNo());
    }

    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void pageRefundsUsesRefundNoAsAnExactPredicate() {
        final Page<PayRefundTrade> page = Page.of(1L, 20L);
        page.setRecords(List.of());
        when(refundTradeMapper.selectPage(any(), any())).thenReturn(page);
        final RefundTradeQueryVO query = new RefundTradeQueryVO();
        query.setRefundNo("RF-SBX-1001");

        refundTradeService.pageRefunds(query);

        final ArgumentCaptor<LambdaQueryWrapper> wrapper = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(refundTradeMapper).selectPage(any(), wrapper.capture());
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "refund-test"),
                PayRefundTrade.class);
        wrapper.getValue().getSqlSegment();
        assertEquals(true, wrapper.getValue().getParamNameValuePairs().containsValue("RF-SBX-1001"));
    }

    @Test
    void getRefund_notFound_throwNotFound() {
        when(refundTradeMapper.selectById(766999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> refundTradeService.getRefund(766999L));
    }
}
