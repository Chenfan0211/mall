package com.mall.station.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.api.finance.command.FinanceWithdrawCommand;
import com.mall.api.finance.command.WithdrawApplyCommand;
import com.mall.api.notify.command.NotifyMessageCommand;
import com.mall.api.finance.dto.CommissionDetailDTO;
import com.mall.api.finance.dto.FinanceAccountDTO;
import com.mall.api.finance.dto.FinanceAccountFlowDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.station.dto.StationMessageDTO;
import com.mall.api.station.vo.StationFinanceQueryVO;
import com.mall.api.station.vo.StationMessageQueryVO;
import com.mall.api.station.vo.StationWithdrawApplyVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.station.convert.StationConvert;
import com.mall.station.entity.FinAccount;
import com.mall.station.entity.FinAccountFlow;
import com.mall.station.entity.FinCommissionDetail;
import com.mall.station.entity.FinWithdrawApply;
import com.mall.station.entity.MsgRecord;
import com.mall.station.mapper.FinAccountFlowMapper;
import com.mall.station.mapper.FinAccountMapper;
import com.mall.station.mapper.FinCommissionDetailMapper;
import com.mall.station.mapper.FinWithdrawApplyMapper;
import com.mall.station.mapper.MsgRecordMapper;
import com.mall.station.service.StationFinanceService;
import java.util.Objects;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class StationFinanceServiceImpl extends StationReadSupport implements StationFinanceService {

    private static final Long MSG_RECEIVER_SUPPLIER = 2L;
    private static final Long MSG_RECEIVER_STATION = 4L;
    private static final Long MSG_RECEIVER_LEADER = 5L;
    private static final List<Long> ORDINARY_MESSAGE_RECEIVER_TYPES = List.of(
            MSG_RECEIVER_SUPPLIER, MSG_RECEIVER_STATION, MSG_RECEIVER_LEADER);

    private final FinAccountMapper accountMapper;
    private final FinAccountFlowMapper accountFlowMapper;
    private final FinCommissionDetailMapper commissionDetailMapper;
    private final FinWithdrawApplyMapper withdrawApplyMapper;
    private final MsgRecordMapper msgRecordMapper;
    private final StationConvert stationConvert;
    private final FinanceWithdrawCommand financeWithdrawCommand;
    private final NotifyMessageCommand notifyMessageCommand;

    public StationFinanceServiceImpl(
            final FinAccountMapper accountMapper,
            final FinAccountFlowMapper accountFlowMapper,
            final FinCommissionDetailMapper commissionDetailMapper,
            final FinWithdrawApplyMapper withdrawApplyMapper,
            final MsgRecordMapper msgRecordMapper,
            final StationConvert stationConvert,
            final FinanceWithdrawCommand financeWithdrawCommand,
            final NotifyMessageCommand notifyMessageCommand) {
        this.accountMapper = accountMapper;
        this.accountFlowMapper = accountFlowMapper;
        this.commissionDetailMapper = commissionDetailMapper;
        this.withdrawApplyMapper = withdrawApplyMapper;
        this.msgRecordMapper = msgRecordMapper;
        this.stationConvert = stationConvert;
        this.financeWithdrawCommand = financeWithdrawCommand;
        this.notifyMessageCommand = notifyMessageCommand;
    }

    @Override
    public PageResult<FinanceAccountDTO> pageAccounts(final StationFinanceQueryVO query) {
        final StationFinanceQueryVO safeQuery = query == null ? new StationFinanceQueryVO() : query;
        final LambdaQueryWrapper<FinAccount> wrapper = new LambdaQueryWrapper<FinAccount>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(FinAccount::getAccountNo, safeQuery.getKeyword()))
                .eq(safeQuery.getSubjectType() != null, FinAccount::getSubjectType, safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinAccount::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getStatus() != null, FinAccount::getStatus, safeQuery.getStatus())
                .orderByDesc(FinAccount::getId);
        return toPage(safeQuery, accountMapper, wrapper, stationConvert::toFinanceAccountDTO);
    }

    @Override
    public FinanceAccountDTO getAccount(final Long id) {
        return getById(id, accountMapper, stationConvert::toFinanceAccountDTO, "财务账户");
    }

    @Override
    public PageResult<FinanceAccountFlowDTO> pageAccountFlows(final StationFinanceQueryVO query) {
        final StationFinanceQueryVO safeQuery = query == null ? new StationFinanceQueryVO() : query;
        final LambdaQueryWrapper<FinAccountFlow> wrapper = new LambdaQueryWrapper<FinAccountFlow>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(FinAccountFlow::getFlowNo, safeQuery.getKeyword())
                        .or()
                        .like(FinAccountFlow::getBizNo, safeQuery.getKeyword()))
                .eq(safeQuery.getAccountId() != null, FinAccountFlow::getAccountId, safeQuery.getAccountId())
                .eq(safeQuery.getSubjectType() != null, FinAccountFlow::getSubjectType, safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinAccountFlow::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getFlowType() != null, FinAccountFlow::getFlowType, safeQuery.getFlowType())
                .eq(safeQuery.getDirection() != null, FinAccountFlow::getDirection, safeQuery.getDirection())
                .orderByDesc(FinAccountFlow::getId);
        return toPage(safeQuery, accountFlowMapper, wrapper, stationConvert::toFinanceAccountFlowDTO);
    }

    @Override
    public FinanceAccountFlowDTO getAccountFlow(final Long id) {
        return getById(id, accountFlowMapper, stationConvert::toFinanceAccountFlowDTO, "账户流水");
    }

    @Override
    public PageResult<CommissionDetailDTO> pageCommissions(final StationFinanceQueryVO query) {
        final StationFinanceQueryVO safeQuery = query == null ? new StationFinanceQueryVO() : query;
        final LambdaQueryWrapper<FinCommissionDetail> wrapper = new LambdaQueryWrapper<FinCommissionDetail>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(FinCommissionDetail::getCommissionNo, safeQuery.getKeyword()))
                .eq(safeQuery.getSubjectType() != null, FinCommissionDetail::getSubjectType,
                        safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinCommissionDetail::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getStationId() != null, FinCommissionDetail::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getStatus() != null, FinCommissionDetail::getStatus, safeQuery.getStatus())
                .orderByDesc(FinCommissionDetail::getId);
        return toPage(safeQuery, commissionDetailMapper, wrapper, stationConvert::toCommissionDetailDTO);
    }

    @Override
    public CommissionDetailDTO getCommission(final Long id) {
        return getById(id, commissionDetailMapper, stationConvert::toCommissionDetailDTO, "佣金明细");
    }

    @Override
    public PageResult<WithdrawApplyDTO> pageWithdraws(final StationFinanceQueryVO query) {
        final StationFinanceQueryVO safeQuery = query == null ? new StationFinanceQueryVO() : query;
        final LambdaQueryWrapper<FinWithdrawApply> wrapper = new LambdaQueryWrapper<FinWithdrawApply>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(FinWithdrawApply::getWithdrawNo, safeQuery.getKeyword()))
                .eq(safeQuery.getAccountId() != null, FinWithdrawApply::getAccountId, safeQuery.getAccountId())
                .eq(safeQuery.getSubjectType() != null, FinWithdrawApply::getSubjectType,
                        safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinWithdrawApply::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getAuditStatus() != null, FinWithdrawApply::getAuditStatus,
                        safeQuery.getAuditStatus())
                .eq(safeQuery.getPayStatus() != null, FinWithdrawApply::getPayStatus, safeQuery.getPayStatus())
                .orderByDesc(FinWithdrawApply::getId);
        final PageResult<WithdrawApplyDTO> page = toPage(safeQuery, withdrawApplyMapper, wrapper,
                stationConvert::toWithdrawApplyDTO);
        page.getList().forEach(this::maskWithdrawAccountNo);
        return page;
    }

    @Override
    public WithdrawApplyDTO getWithdraw(final Long id) {
        final WithdrawApplyDTO dto = getById(id, withdrawApplyMapper, stationConvert::toWithdrawApplyDTO, "提现申请");
        maskWithdrawAccountNo(dto);
        return dto;
    }

    @Override
    @Transactional
    public WithdrawApplyDTO applyWithdraw(final StationWithdrawApplyVO request) {
        if (request == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现申请不能为空");
        }
        final WithdrawApplyCommand command = new WithdrawApplyCommand();
        command.setWithdrawAmount(request.getWithdrawAmount());
        command.setReceiveAccountName(request.getReceiveAccountName());
        command.setReceiveAccountNo(request.getReceiveAccountNo());
        command.setIdempotentKey(request.getIdempotentKey());
        return financeWithdrawCommand.applyWithdraw(command);
    }

    @Override
    @Transactional
    public WithdrawApplyDTO cancelWithdraw(final Long id) {
        return financeWithdrawCommand.cancelWithdraw(id);
    }

    @Override
    public PageResult<StationMessageDTO> pageMessages(final StationMessageQueryVO query) {
        final StationMessageQueryVO safeQuery = query == null ? new StationMessageQueryVO() : query;
        final LambdaQueryWrapper<MsgRecord> wrapper = new LambdaQueryWrapper<MsgRecord>()
                .in(MsgRecord::getReceiverType, ORDINARY_MESSAGE_RECEIVER_TYPES)
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(MsgRecord::getMsgNo, safeQuery.getKeyword())
                        .or()
                        .like(MsgRecord::getTitle, safeQuery.getKeyword())
                        .or()
                        .like(MsgRecord::getContent, safeQuery.getKeyword()))
                .eq(safeQuery.getReceiverType() != null, MsgRecord::getReceiverType, safeQuery.getReceiverType())
                .eq(safeQuery.getReceiverId() != null, MsgRecord::getReceiverId, safeQuery.getReceiverId())
                .eq(safeQuery.getChannelType() != null, MsgRecord::getChannelType, safeQuery.getChannelType())
                .eq(safeQuery.getReadStatus() != null, MsgRecord::getReadStatus, safeQuery.getReadStatus())
                .eq(safeQuery.getSendStatus() != null, MsgRecord::getSendStatus, safeQuery.getSendStatus())
                .eq(StringUtils.hasText(safeQuery.getBizType()), MsgRecord::getBizType, safeQuery.getBizType())
                .eq(StringUtils.hasText(safeQuery.getBizNo()), MsgRecord::getBizNo, safeQuery.getBizNo())
                .orderByDesc(MsgRecord::getId);
        return toPage(safeQuery, msgRecordMapper, wrapper, stationConvert::toStationMessageDTO);
    }

    @Override
    public StationMessageDTO getMessage(final Long id) {
        return getById(id, msgRecordMapper, stationConvert::toStationMessageDTO, "消息");
    }

    @Override
    @Transactional
    public StationMessageDTO markMessageRead(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "消息ID不能为空");
        }
        notifyMessageCommand.markRead(id);
        return getMessage(id);
    }

    private void maskWithdrawAccountNo(final WithdrawApplyDTO dto) {
        if (dto != null && StringUtils.hasText(dto.getReceiveAccountNo())) {
            dto.setReceiveAccountNo("****");
        }
    }

}
