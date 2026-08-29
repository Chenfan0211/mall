package com.mall.aftersale.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.aftersale.convert.AfterSaleConvert;
import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.aftersale.entity.AfsAfterSaleItem;
import com.mall.aftersale.entity.AfsAuditLog;
import com.mall.aftersale.mapper.AfsAfterSaleMapper;
import com.mall.aftersale.mapper.AfsAfterSaleItemMapper;
import com.mall.aftersale.mapper.AfsAuditLogMapper;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.security.MallLoginUser;
import java.math.BigDecimal;
import java.util.List;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class AfterSaleServiceImplTest {

    @Mock
    private AfsAfterSaleMapper afterSaleMapper;

    @Mock
    private AfsAfterSaleItemMapper afterSaleItemMapper;

    @Mock
    private AfsAuditLogMapper auditLogMapper;

    @Mock
    private AfterSaleConvert afterSaleConvert;

    @InjectMocks
    private AfterSaleServiceImpl afterSaleService;

    @BeforeEach
    void setUp() {
        final MallLoginUser loginUser = new MallLoginUser(700005L, "tester", "admin");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                loginUser,
                null,
                List.of(new SimpleGrantedAuthority("aftersale:audit"))));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void pageAfterSales_success() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767001L);
        afterSale.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767001L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        final Page<AfsAfterSale> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(afterSale));
        when(afterSaleMapper.selectPage(any(), any())).thenReturn(page);
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final PageResult<AfterSaleDTO> result = afterSaleService.pageAfterSales(null);

        assertEquals(1L, result.getTotal());
        assertEquals("AFS_TEST_WAIT_AUDIT", result.getList().get(0).getAfterSaleNo());
    }

    @Test
    void getAfterSale_notFound_throwNotFound() {
        when(afterSaleMapper.selectById(767999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> afterSaleService.getAfterSale(767999L));
    }

    @Test
    void approveAfterSale_waitAudit_shouldSetApprovedQtyAndWriteAuditLog() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767001L);
        afterSale.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        afterSale.setAfterSaleType(1L);
        afterSale.setStatus(10L);
        final AfsAfterSaleItem firstItem = buildItem(767101L, 1L, 0L);
        final AfsAfterSaleItem secondItem = buildItem(767102L, 2L, 0L);
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767001L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_WAIT_AUDIT");
        when(afterSaleMapper.selectById(767001L)).thenReturn(afterSale);
        when(afterSaleItemMapper.selectList(any())).thenReturn(List.of(firstItem, secondItem));
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final AfterSaleDTO result = afterSaleService.approveAfterSale(767001L);

        assertEquals("AFS_TEST_WAIT_AUDIT", result.getAfterSaleNo());
        assertEquals(30L, afterSale.getStatus());
        assertEquals(1L, firstItem.getApprovedQty());
        assertEquals(2L, secondItem.getApprovedQty());
        verify(afterSaleMapper).updateById(afterSale);
        verify(afterSaleItemMapper).updateById(firstItem);
        verify(afterSaleItemMapper).updateById(secondItem);
        final ArgumentCaptor<AfsAuditLog> logCaptor = ArgumentCaptor.forClass(AfsAuditLog.class);
        verify(auditLogMapper).insert(logCaptor.capture());
        assertEquals(1L, logCaptor.getValue().getAuditAction());
        assertEquals(10L, logCaptor.getValue().getBeforeStatus());
        assertEquals(30L, logCaptor.getValue().getAfterStatus());
        assertEquals(700005L, logCaptor.getValue().getAuditAccountId());
        assertEquals("审核通过", logCaptor.getValue().getAuditReason());
    }

    @Test
    void rejectAfterSale_waitAudit_shouldResetApprovedQtyAndWriteAuditLog() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767006L);
        afterSale.setAfterSaleNo("AFS_TEST_REJECT");
        afterSale.setAfterSaleType(2L);
        afterSale.setStatus(10L);
        final AfsAfterSaleItem item = buildItem(767201L, 3L, 2L);
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767006L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_REJECT");
        when(afterSaleMapper.selectById(767006L)).thenReturn(afterSale);
        when(afterSaleItemMapper.selectList(any())).thenReturn(List.of(item));
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final AfterSaleDTO result = afterSaleService.rejectAfterSale(767006L);

        assertEquals("AFS_TEST_REJECT", result.getAfterSaleNo());
        assertEquals(60L, afterSale.getStatus());
        assertEquals(0L, item.getApprovedQty());
        verify(afterSaleMapper).updateById(afterSale);
        verify(afterSaleItemMapper).updateById(item);
        final ArgumentCaptor<AfsAuditLog> logCaptor = ArgumentCaptor.forClass(AfsAuditLog.class);
        verify(auditLogMapper).insert(logCaptor.capture());
        assertEquals(2L, logCaptor.getValue().getAuditAction());
        assertEquals(10L, logCaptor.getValue().getBeforeStatus());
        assertEquals(60L, logCaptor.getValue().getAfterStatus());
        assertEquals(700005L, logCaptor.getValue().getAuditAccountId());
    }

    @Test
    void approveAfterSale_repeatSameResult_shouldReturnCurrentStateWithoutWriting() {
        final AfsAfterSale afterSale = new AfsAfterSale();
        afterSale.setId(767003L);
        afterSale.setAfterSaleNo("AFS_TEST_WAIT_REFUND");
        afterSale.setAfterSaleType(1L);
        afterSale.setStatus(30L);
        final AfterSaleDTO afterSaleDTO = new AfterSaleDTO();
        afterSaleDTO.setId(767003L);
        afterSaleDTO.setAfterSaleNo("AFS_TEST_WAIT_REFUND");
        when(afterSaleMapper.selectById(767003L)).thenReturn(afterSale);
        when(afterSaleConvert.toAfterSaleDTO(afterSale)).thenReturn(afterSaleDTO);

        final AfterSaleDTO result = afterSaleService.approveAfterSale(767003L);

        assertEquals("AFS_TEST_WAIT_REFUND", result.getAfterSaleNo());
        verify(afterSaleMapper, never()).updateById(afterSale);
        verify(afterSaleItemMapper, never()).updateById(org.mockito.ArgumentMatchers.any(AfsAfterSaleItem.class));
        verify(auditLogMapper, never()).insert(org.mockito.ArgumentMatchers.any(AfsAuditLog.class));
    }

    private AfsAfterSaleItem buildItem(final Long id, final Long applyQty, final Long approvedQty) {
        final AfsAfterSaleItem item = new AfsAfterSaleItem();
        item.setId(id);
        item.setApplyQty(applyQty);
        item.setApprovedQty(approvedQty);
        item.setRefundAmount(BigDecimal.ONE);
        return item;
    }
}
