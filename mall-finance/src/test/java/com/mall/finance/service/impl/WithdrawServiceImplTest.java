package com.mall.finance.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.finance.dto.DepositRecordDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.finance.vo.WithdrawAuditVO;
import com.mall.api.finance.vo.WithdrawPayVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.finance.convert.FinanceConvert;
import com.mall.finance.entity.FinDepositRecord;
import com.mall.finance.entity.FinWithdrawApply;
import com.mall.finance.mapper.FinDepositRecordMapper;
import com.mall.finance.mapper.FinAccountFlowMapper;
import com.mall.finance.mapper.FinAccountMapper;
import com.mall.finance.mapper.FinWithdrawApplyMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WithdrawServiceImplTest {

    @Mock
    private FinWithdrawApplyMapper withdrawApplyMapper;

    @Mock
    private FinDepositRecordMapper depositRecordMapper;

    @Mock
    private FinAccountMapper accountMapper;

    @Mock
    private FinAccountFlowMapper accountFlowMapper;

    @Mock
    private FinanceConvert financeConvert;

    @InjectMocks
    private WithdrawServiceImpl withdrawService;

    @Test
    void pageWithdrawApplies_success() {
        final FinWithdrawApply withdrawApply = new FinWithdrawApply();
        withdrawApply.setId(790401L);
        withdrawApply.setWithdrawNo("WD_TEST_WAIT");
        final WithdrawApplyDTO withdrawDTO = new WithdrawApplyDTO();
        withdrawDTO.setId(790401L);
        withdrawDTO.setWithdrawNo("WD_TEST_WAIT");
        final Page<FinWithdrawApply> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(withdrawApply));
        when(withdrawApplyMapper.selectPage(any(), any())).thenReturn(page);
        when(financeConvert.toWithdrawApplyDTO(withdrawApply)).thenReturn(withdrawDTO);

        final PageResult<WithdrawApplyDTO> result = withdrawService.pageWithdrawApplies(null);

        assertEquals(1L, result.getTotal());
        assertEquals("WD_TEST_WAIT", result.getList().get(0).getWithdrawNo());
    }

    @Test
    void getWithdrawApply_notFound_throwNotFound() {
        when(withdrawApplyMapper.selectById(790999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> withdrawService.getWithdrawApply(790999L));
    }

    @Test
    void pageDepositRecords_success() {
        final FinDepositRecord depositRecord = new FinDepositRecord();
        depositRecord.setId(790501L);
        depositRecord.setDepositNo("DEP_TEST_FROZEN");
        final DepositRecordDTO depositDTO = new DepositRecordDTO();
        depositDTO.setId(790501L);
        depositDTO.setDepositNo("DEP_TEST_FROZEN");
        final Page<FinDepositRecord> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(depositRecord));
        when(depositRecordMapper.selectPage(any(), any())).thenReturn(page);
        when(financeConvert.toDepositRecordDTO(depositRecord)).thenReturn(depositDTO);

        final PageResult<DepositRecordDTO> result = withdrawService.pageDepositRecords(null);

        assertEquals(1L, result.getTotal());
        assertEquals("DEP_TEST_FROZEN", result.getList().get(0).getDepositNo());
    }

    @Test
    void getDepositRecord_notFound_throwNotFound() {
        when(depositRecordMapper.selectById(790999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> withdrawService.getDepositRecord(790999L));
    }

    @Test
    void auditWithdraw_rejectUnfreezesAccountAndIsIdempotent() {
        final FinWithdrawApply apply = withdraw(790401L, 10L, 10L, "100.00");
        final com.mall.finance.entity.FinAccount account = account("200.00", "100.00");
        when(withdrawApplyMapper.selectById(790401L)).thenReturn(apply);
        when(accountMapper.selectById(790002L)).thenReturn(account);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());
        final WithdrawAuditVO request = new WithdrawAuditVO();
        request.setApproved(false);
        request.setRemark("余额异常");

        withdrawService.auditWithdraw(790401L, request);

        assertEquals(30L, apply.getAuditStatus());
        assertEquals("300.00", account.getAvailableAmount().toPlainString());
        assertEquals("0.00", account.getFrozenAmount().toPlainString());
        withdrawService.auditWithdraw(790401L, request);
        org.mockito.Mockito.verify(withdrawApplyMapper, org.mockito.Mockito.times(1)).updateById(apply);
    }

    @Test
    void executeWithdraw_successConsumesFrozenAmount() {
        final FinWithdrawApply apply = withdraw(790401L, 20L, 10L, "100.00");
        final com.mall.finance.entity.FinAccount account = account("200.00", "100.00");
        when(withdrawApplyMapper.selectById(790401L)).thenReturn(apply);
        when(accountMapper.selectById(790002L)).thenReturn(account);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());
        final WithdrawPayVO request = new WithdrawPayVO();
        request.setSuccess(true);
        request.setChannelPayNo("CHANNEL-WD-1");

        withdrawService.executeWithdraw(790401L, request);

        assertEquals(30L, apply.getPayStatus());
        assertEquals("0.00", account.getFrozenAmount().toPlainString());
        org.mockito.Mockito.verify(accountFlowMapper).insert(org.mockito.ArgumentMatchers.any(com.mall.finance.entity.FinAccountFlow.class));
    }

    private FinWithdrawApply withdraw(final Long id, final Long auditStatus, final Long payStatus,
            final String amount) {
        final FinWithdrawApply apply = new FinWithdrawApply();
        apply.setId(id);
        apply.setWithdrawNo("WD_TEST");
        apply.setAccountId(790002L);
        apply.setSubjectType(2L);
        apply.setSubjectId(720001L);
        apply.setWithdrawAmount(new java.math.BigDecimal(amount));
        apply.setAuditStatus(auditStatus);
        apply.setPayStatus(payStatus);
        return apply;
    }

    private com.mall.finance.entity.FinAccount account(final String available, final String frozen) {
        final com.mall.finance.entity.FinAccount account = new com.mall.finance.entity.FinAccount();
        account.setId(790002L);
        account.setSubjectType(2L);
        account.setSubjectId(720001L);
        account.setStatus(1L);
        account.setAvailableAmount(new java.math.BigDecimal(available));
        account.setFrozenAmount(new java.math.BigDecimal(frozen));
        return account;
    }
}
