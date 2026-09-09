package com.mall.finance.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.finance.dto.DepositRecordDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.finance.command.WithdrawApplyCommand;
import com.mall.api.finance.vo.WithdrawAuditVO;
import com.mall.api.finance.vo.WithdrawPayVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.finance.convert.FinanceConvert;
import com.mall.finance.entity.FinDepositRecord;
import com.mall.finance.entity.FinWithdrawApply;
import com.mall.finance.mapper.FinDepositRecordMapper;
import com.mall.finance.mapper.FinAccountFlowMapper;
import com.mall.finance.mapper.FinAccountMapper;
import com.mall.finance.mapper.FinWithdrawApplyMapper;
import com.mall.finance.security.WithdrawAccountCipher;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import com.mall.common.security.MallLoginUser;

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

    @Mock
    private WithdrawAccountCipher withdrawAccountCipher;

    @Mock
    private OutboxPublisher outboxPublisher;

    @InjectMocks
    private WithdrawServiceImpl withdrawService;

    @BeforeEach
    void setUp() {
        final MallLoginUser loginUser = new MallLoginUser(790005L, "finance-tester", "admin");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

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
    void applyWithdraw_derivesAccountFromAuthenticatedSubjectAndUsesAtomicFreeze() {
        final MallLoginUser subjectUser = new MallLoginUser(790005L, "station-leader", "station", 5L, 720001L);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(subjectUser, null,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(
                        "station:withdraw:apply"))));
        final com.mall.finance.entity.FinAccount account = account("200.00", "0.00");
        account.setSubjectType(5L);
        account.setSubjectId(720001L);
        final WithdrawApplyCommand command = new WithdrawApplyCommand();
        command.setWithdrawAmount(new java.math.BigDecimal("100.00"));
        command.setReceiveAccountName("自提点负责人");
        command.setReceiveAccountNo("622200000001");
        command.setIdempotentKey("station-withdraw-001");
        final WithdrawApplyDTO dto = new WithdrawApplyDTO();
        when(accountMapper.selectOne(any())).thenReturn(account);
        when(withdrawApplyMapper.insert(any(FinWithdrawApply.class))).thenReturn(1);
        when(accountMapper.freezeAvailableAmount(eq(5L), eq(720001L), eq(command.getWithdrawAmount()), any()))
                .thenReturn(1);
        when(withdrawAccountCipher.encrypt(command.getReceiveAccountNo())).thenReturn("v1.ciphertext");
        when(financeConvert.toWithdrawApplyDTO(any(FinWithdrawApply.class))).thenReturn(dto);

        final WithdrawApplyDTO result = withdrawService.applyWithdraw(command);

        assertEquals("********0001", result.getReceiveAccountNo());
        final ArgumentCaptor<FinWithdrawApply> saved = ArgumentCaptor.forClass(FinWithdrawApply.class);
        verify(withdrawApplyMapper).insert(saved.capture());
        assertEquals("v1.ciphertext", saved.getValue().getReceiveAccountCipher());
        assertEquals("0001", saved.getValue().getReceiveAccountLast4());
        assertEquals("v1", saved.getValue().getKeyVersion());
        assertEquals("********0001", saved.getValue().getReceiveAccountNo());
        verify(accountMapper).freezeAvailableAmount(eq(5L), eq(720001L), eq(command.getWithdrawAmount()), any());
        verify(accountMapper, never()).updateById(any(com.mall.finance.entity.FinAccount.class));
        final ArgumentCaptor<EventEnvelope> audit = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(outboxPublisher).enqueue(audit.capture());
        assertEquals("OPERATION_AUDIT", audit.getValue().getEventType());
    }

    @Test
    void auditWithdraw_rejectUnfreezesAccountAndIsIdempotent() {
        final FinWithdrawApply apply = withdraw(790401L, 10L, 10L, "100.00");
        final com.mall.finance.entity.FinAccount account = account("200.00", "100.00");
        when(withdrawApplyMapper.selectById(790401L)).thenReturn(apply);
        when(withdrawApplyMapper.compareAndSetAuditStatus(eq(790401L), eq(10L), eq(30L), any(), any(), any(), any()))
                .thenReturn(1);
        when(accountMapper.selectById(790002L)).thenReturn(account);
        when(accountMapper.unfreezeAvailableAmount(eq(790002L), any(), any())).thenReturn(1);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());
        final WithdrawAuditVO request = new WithdrawAuditVO();
        request.setApproved(false);
        request.setRemark("余额异常");

        withdrawService.auditWithdraw(790401L, request);

        assertEquals(30L, apply.getAuditStatus());
        assertEquals("300.00", account.getAvailableAmount().toPlainString());
        assertEquals("0.00", account.getFrozenAmount().toPlainString());
        withdrawService.auditWithdraw(790401L, request);
        verify(withdrawApplyMapper).compareAndSetAuditStatus(eq(790401L), eq(10L), eq(30L), any(), any(), any(), any());
        verify(withdrawApplyMapper, never()).updateById(apply);
    }

    @Test
    void auditWithdraw_approveRepeatOnlyClaimsPendingStatusOnce() {
        final FinWithdrawApply apply = withdraw(790404L, 10L, 10L, "100.00");
        final WithdrawAuditVO request = new WithdrawAuditVO();
        request.setApproved(true);
        when(withdrawApplyMapper.selectById(790404L)).thenReturn(apply);
        when(withdrawApplyMapper.compareAndSetAuditStatus(eq(790404L), eq(10L), eq(20L), any(), any(), any(), any()))
                .thenReturn(1);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());

        withdrawService.auditWithdraw(790404L, request);
        withdrawService.auditWithdraw(790404L, request);

        verify(withdrawApplyMapper).compareAndSetAuditStatus(eq(790404L), eq(10L), eq(20L), any(), any(), any(), any());
        verify(accountMapper, never()).updateById(any(com.mall.finance.entity.FinAccount.class));
        verify(accountFlowMapper, never()).insert(any(com.mall.finance.entity.FinAccountFlow.class));
    }

    @Test
    void auditWithdraw_usesAuthenticatedAccountInsteadOfClientOperatorId() {
        final FinWithdrawApply apply = withdraw(790406L, 10L, 10L, "100.00");
        final WithdrawAuditVO request = new WithdrawAuditVO();
        request.setApproved(true);
        request.setOperatorId(999999L);
        when(withdrawApplyMapper.selectById(790406L)).thenReturn(apply);
        when(withdrawApplyMapper.compareAndSetAuditStatus(eq(790406L), eq(10L), eq(20L), eq(790005L), any(), any(), any()))
                .thenReturn(1);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());

        withdrawService.auditWithdraw(790406L, request);

        verify(withdrawApplyMapper).compareAndSetAuditStatus(eq(790406L), eq(10L), eq(20L), eq(790005L), any(), any(), any());
    }

    @Test
    void executeWithdraw_successConsumesFrozenAmount() {
        final FinWithdrawApply apply = withdraw(790401L, 20L, 10L, "100.00");
        final com.mall.finance.entity.FinAccount account = account("200.00", "100.00");
        when(withdrawApplyMapper.selectById(790401L)).thenReturn(apply);
        when(withdrawApplyMapper.compareAndSetPayStatus(eq(790401L), eq(10L), eq(20L), any(), any(), any()))
                .thenReturn(1);
        when(withdrawApplyMapper.compareAndSetPayStatus(eq(790401L), eq(20L), eq(30L), any(), any(), any()))
                .thenReturn(1);
        when(accountMapper.selectById(790002L)).thenReturn(account);
        when(accountMapper.consumeFrozenAmount(eq(790002L), any(), any())).thenReturn(1);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());
        final WithdrawPayVO request = new WithdrawPayVO();
        request.setSuccess(true);
        request.setChannelPayNo("CHANNEL-WD-1");

        withdrawService.executeWithdraw(790401L, request);

        assertEquals(30L, apply.getPayStatus());
        assertEquals("0.00", account.getFrozenAmount().toPlainString());
        org.mockito.Mockito.verify(accountFlowMapper).insert(org.mockito.ArgumentMatchers.any(com.mall.finance.entity.FinAccountFlow.class));
    }

    @Test
    void executeWithdraw_successRepeatConsumesFrozenAmountAndWritesFlowOnce() {
        final FinWithdrawApply apply = withdraw(790405L, 20L, 10L, "100.00");
        final com.mall.finance.entity.FinAccount account = account("200.00", "100.00");
        final WithdrawPayVO request = new WithdrawPayVO();
        request.setSuccess(true);
        request.setChannelPayNo("CHANNEL-WD-REPEAT");
        when(withdrawApplyMapper.selectById(790405L)).thenReturn(apply);
        when(accountMapper.selectById(790002L)).thenReturn(account);
        when(withdrawApplyMapper.compareAndSetPayStatus(eq(790405L), eq(10L), eq(20L), any(), any(), any()))
                .thenReturn(1);
        when(withdrawApplyMapper.compareAndSetPayStatus(eq(790405L), eq(20L), eq(30L), any(), any(), any()))
                .thenReturn(1);
        when(accountMapper.consumeFrozenAmount(eq(790002L), any(), any())).thenReturn(1);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());

        withdrawService.executeWithdraw(790405L, request);
        withdrawService.executeWithdraw(790405L, request);

        verify(accountMapper).consumeFrozenAmount(eq(790002L), any(), any());
        verify(accountFlowMapper).insert(any(com.mall.finance.entity.FinAccountFlow.class));
    }

    @Test
    void executeWithdraw_failureStoresChannelFailureSeparatelyFromAuditRemark() {
        final FinWithdrawApply apply = withdraw(790401L, 20L, 10L, "100.00");
        apply.setAuditRemark("审核通过");
        when(withdrawApplyMapper.selectById(790401L)).thenReturn(apply);
        when(withdrawApplyMapper.compareAndSetPayStatus(eq(790401L), eq(10L), eq(40L), any(), any(), any()))
                .thenReturn(1);
        when(financeConvert.toWithdrawApplyDTO(apply)).thenReturn(new WithdrawApplyDTO());
        final WithdrawPayVO request = new WithdrawPayVO();
        request.setSuccess(false);
        request.setChannelPayNo("CHANNEL-WD-FAIL-1");
        request.setFailReason("渠道超时");

        withdrawService.executeWithdraw(790401L, request);

        assertEquals("CHANNEL-WD-FAIL-1", apply.getChannelPayNo());
        assertEquals("渠道超时", apply.getPayFailReason());
        assertEquals("审核通过", apply.getAuditRemark());
    }

    @Test
    void executeWithdraw_productionWithoutPayoutChannel_isRejectedBeforeMutation() {
        org.springframework.test.util.ReflectionTestUtils.setField(withdrawService, "activeProfile", "prod");
        org.springframework.test.util.ReflectionTestUtils.setField(withdrawService, "payoutEnabled", false);
        final WithdrawPayVO request = new WithdrawPayVO();
        request.setSuccess(true);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> withdrawService.executeWithdraw(790401L, request));

        assertEquals("代付渠道未配置，生产环境暂不支持打款", exception.getMessage());
        verify(withdrawApplyMapper, never()).selectById(any());
    }

    @Test
    void auditWithdraw_whenConcurrentRejectWins_shouldNotUnfreezeTwice() {
        final FinWithdrawApply pending = withdraw(790402L, 10L, 10L, "100.00");
        final FinWithdrawApply rejected = withdraw(790402L, 30L, 10L, "100.00");
        final com.mall.finance.entity.FinAccount account = account("200.00", "100.00");
        final WithdrawAuditVO request = new WithdrawAuditVO();
        request.setApproved(false);
        when(withdrawApplyMapper.selectById(790402L)).thenReturn(pending);
        when(withdrawApplyMapper.selectByIdForUpdate(790402L)).thenReturn(rejected);
        when(withdrawApplyMapper.compareAndSetAuditStatus(eq(790402L), eq(10L), eq(30L), any(), any(), any(), any()))
                .thenReturn(0);
        when(financeConvert.toWithdrawApplyDTO(rejected)).thenReturn(new WithdrawApplyDTO());

        withdrawService.auditWithdraw(790402L, request);

        verify(accountMapper, never()).selectById(any());
        verify(accountMapper, never()).updateById(any(com.mall.finance.entity.FinAccount.class));
        verify(accountFlowMapper, never()).insert(any(com.mall.finance.entity.FinAccountFlow.class));
    }

    @Test
    void executeWithdraw_whenConcurrentPaymentWins_shouldNotConsumeFrozenAmountTwice() {
        final FinWithdrawApply pending = withdraw(790403L, 20L, 10L, "100.00");
        final FinWithdrawApply paid = withdraw(790403L, 20L, 30L, "100.00");
        final WithdrawPayVO request = new WithdrawPayVO();
        request.setSuccess(true);
        request.setChannelPayNo("CHANNEL-WD-2");
        when(withdrawApplyMapper.selectById(790403L)).thenReturn(pending);
        when(withdrawApplyMapper.selectByIdForUpdate(790403L)).thenReturn(paid);
        when(withdrawApplyMapper.compareAndSetPayStatus(eq(790403L), eq(10L), eq(20L), any(), any(), any()))
                .thenReturn(0);
        when(financeConvert.toWithdrawApplyDTO(paid)).thenReturn(new WithdrawApplyDTO());

        withdrawService.executeWithdraw(790403L, request);

        verify(accountMapper, never()).selectById(any());
        verify(accountMapper, never()).updateById(any(com.mall.finance.entity.FinAccount.class));
        verify(accountFlowMapper, never()).insert(any(com.mall.finance.entity.FinAccountFlow.class));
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
