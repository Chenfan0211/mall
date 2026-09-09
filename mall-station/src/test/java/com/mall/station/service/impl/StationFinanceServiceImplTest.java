package com.mall.station.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mall.api.finance.dto.FinanceAccountDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.station.dto.StationMessageDTO;
import com.mall.api.station.vo.StationMessageQueryVO;
import com.mall.api.station.vo.StationWithdrawApplyVO;
import com.mall.api.finance.command.FinanceWithdrawCommand;
import com.mall.api.finance.command.WithdrawApplyCommand;
import com.mall.api.notify.command.NotifyMessageCommand;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.station.convert.StationConvert;
import com.mall.station.entity.FinAccount;
import com.mall.station.entity.FinAccountFlow;
import com.mall.station.entity.FinWithdrawApply;
import com.mall.station.entity.MsgRecord;
import com.mall.station.mapper.FinAccountFlowMapper;
import com.mall.station.mapper.FinAccountMapper;
import com.mall.station.mapper.FinCommissionDetailMapper;
import com.mall.station.mapper.FinWithdrawApplyMapper;
import com.mall.station.mapper.MsgRecordMapper;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StationFinanceServiceImplTest {

    @BeforeAll
    static void initMybatisPlusTableInfo() {
        final MapperBuilderAssistant assistant = new MapperBuilderAssistant(new Configuration(), "");
        assistant.setCurrentNamespace(MsgRecordMapper.class.getName());
        TableInfoHelper.initTableInfo(assistant, MsgRecord.class);
    }

    @Mock
    private FinAccountMapper accountMapper;

    @Mock
    private FinAccountFlowMapper accountFlowMapper;

    @Mock
    private FinCommissionDetailMapper commissionDetailMapper;

    @Mock
    private FinWithdrawApplyMapper withdrawApplyMapper;

    @Mock
    private MsgRecordMapper msgRecordMapper;

    @Mock
    private StationConvert stationConvert;

    @Mock
    private FinanceWithdrawCommand financeWithdrawCommand;

    @Mock
    private NotifyMessageCommand notifyMessageCommand;

    @InjectMocks
    private StationFinanceServiceImpl stationFinanceService;

    @Test
    void pageAccounts_success() {
        final FinAccount account = new FinAccount();
        account.setId(790002L);
        account.setAccountNo("FIN_ACC_STATION");
        final FinanceAccountDTO accountDTO = new FinanceAccountDTO();
        accountDTO.setId(790002L);
        accountDTO.setAccountNo("FIN_ACC_STATION");
        final Page<FinAccount> page = Page.of(1L, 20L);
        page.setTotal(1L);
        page.setRecords(List.of(account));
        when(accountMapper.selectPage(any(), any())).thenReturn(page);
        when(stationConvert.toFinanceAccountDTO(account)).thenReturn(accountDTO);

        final PageResult<FinanceAccountDTO> result = stationFinanceService.pageAccounts(null);

        assertEquals(1L, result.getTotal());
        assertEquals("FIN_ACC_STATION", result.getList().get(0).getAccountNo());
    }

    @Test
    void getAccount_notFound_throwNotFound() {
        when(accountMapper.selectById(790999L)).thenReturn(null);

        assertThrows(BusinessException.class, () -> stationFinanceService.getAccount(790999L));
    }

    @Test
    void applyWithdraw_success() {
        final StationWithdrawApplyVO request = new StationWithdrawApplyVO();
        request.setWithdrawAmount(new java.math.BigDecimal("100.0000"));
        request.setReceiveAccountName("自提点负责人A");
        request.setReceiveAccountNo("622200000001");
        request.setIdempotentKey("station-withdraw-001");
        final WithdrawApplyDTO dto = new WithdrawApplyDTO();
        dto.setAccountId(790002L);
        dto.setAuditStatus(10L);
        when(financeWithdrawCommand.applyWithdraw(any(WithdrawApplyCommand.class))).thenReturn(dto);

        final WithdrawApplyDTO result = stationFinanceService.applyWithdraw(request);

        assertEquals(10L, result.getAuditStatus());
        final ArgumentCaptor<WithdrawApplyCommand> commandCaptor = ArgumentCaptor.forClass(WithdrawApplyCommand.class);
        verify(financeWithdrawCommand).applyWithdraw(commandCaptor.capture());
        assertEquals("station-withdraw-001", commandCaptor.getValue().getIdempotentKey());
    }

    @Test
    void cancelWithdraw_waitAudit_success() {
        final WithdrawApplyDTO dto = new WithdrawApplyDTO();
        dto.setId(790401L);
        dto.setAuditStatus(40L);
        when(financeWithdrawCommand.cancelWithdraw(790401L)).thenReturn(dto);

        final WithdrawApplyDTO result = stationFinanceService.cancelWithdraw(790401L);

        assertEquals(40L, result.getAuditStatus());
        verify(financeWithdrawCommand).cancelWithdraw(790401L);
    }

    @Test
    void markMessageRead_unread_success() {
        final MsgRecord message = new MsgRecord();
        message.setId(792102L);
        message.setReadStatus(0L);
        final StationMessageDTO dto = new StationMessageDTO();
        dto.setId(792102L);
        dto.setReadStatus(1L);
        when(msgRecordMapper.selectById(792102L)).thenReturn(message);
        when(stationConvert.toStationMessageDTO(message)).thenReturn(dto);
        when(notifyMessageCommand.markRead(792102L)).thenReturn(true);

        final StationMessageDTO result = stationFinanceService.markMessageRead(792102L);

        assertEquals(1L, result.getReadStatus());
        verify(notifyMessageCommand).markRead(792102L);
    }

    @Test
    void getWithdraw_masksReceiveAccountNo() {
        final FinWithdrawApply apply = new FinWithdrawApply();
        apply.setId(790401L);
        apply.setReceiveAccountNo("622200000001");
        final WithdrawApplyDTO dto = new WithdrawApplyDTO();
        dto.setReceiveAccountNo("622200000001");
        when(withdrawApplyMapper.selectById(790401L)).thenReturn(apply);
        when(stationConvert.toWithdrawApplyDTO(apply)).thenReturn(dto);

        final WithdrawApplyDTO result = stationFinanceService.getWithdraw(790401L);

        assertEquals("****", result.getReceiveAccountNo());
    }

    @Test
    void pageMessages_systemAuditReceiverRequested_stillRestrictsListToOrdinaryReceiverTypes() {
        final StationMessageQueryVO query = new StationMessageQueryVO();
        query.setReceiverType(0L);
        query.setReceiverId(0L);
        when(msgRecordMapper.selectPage(any(), any())).thenReturn(Page.of(1L, 20L));
        @SuppressWarnings({"unchecked", "rawtypes"})
        final ArgumentCaptor<Wrapper<MsgRecord>> wrapperCaptor = ArgumentCaptor.forClass((Class) Wrapper.class);

        stationFinanceService.pageMessages(query);

        verify(msgRecordMapper).selectPage(any(), wrapperCaptor.capture());
        final String sqlSegment = wrapperCaptor.getValue().getSqlSegment();
        assertTrue(sqlSegment.contains("receiverType IN ("), sqlSegment);
    }
}
