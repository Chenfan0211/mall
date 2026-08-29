package com.mall.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.finance.dto.DepositRecordDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.finance.vo.DepositRecordQueryVO;
import com.mall.api.finance.vo.WithdrawApplyQueryVO;
import com.mall.api.finance.vo.WithdrawAuditVO;
import com.mall.api.finance.vo.WithdrawPayVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.finance.convert.FinanceConvert;
import com.mall.finance.entity.FinDepositRecord;
import com.mall.finance.entity.FinAccount;
import com.mall.finance.entity.FinAccountFlow;
import com.mall.finance.entity.FinWithdrawApply;
import com.mall.finance.mapper.FinAccountFlowMapper;
import com.mall.finance.mapper.FinAccountMapper;
import com.mall.finance.mapper.FinDepositRecordMapper;
import com.mall.finance.mapper.FinWithdrawApplyMapper;
import com.mall.finance.service.WithdrawService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class WithdrawServiceImpl implements WithdrawService {

    private final FinWithdrawApplyMapper withdrawApplyMapper;
    private final FinDepositRecordMapper depositRecordMapper;
    private final FinAccountMapper accountMapper;
    private final FinAccountFlowMapper accountFlowMapper;
    private final FinanceConvert financeConvert;

    public WithdrawServiceImpl(
            final FinWithdrawApplyMapper withdrawApplyMapper,
            final FinDepositRecordMapper depositRecordMapper,
            final FinAccountMapper accountMapper,
            final FinAccountFlowMapper accountFlowMapper,
            final FinanceConvert financeConvert) {
        this.withdrawApplyMapper = withdrawApplyMapper;
        this.depositRecordMapper = depositRecordMapper;
        this.accountMapper = accountMapper;
        this.accountFlowMapper = accountFlowMapper;
        this.financeConvert = financeConvert;
    }

    @Override
    public PageResult<WithdrawApplyDTO> pageWithdrawApplies(final WithdrawApplyQueryVO query) {
        final WithdrawApplyQueryVO safeQuery = query == null ? new WithdrawApplyQueryVO() : query;
        final LambdaQueryWrapper<FinWithdrawApply> wrapper = new LambdaQueryWrapper<FinWithdrawApply>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), FinWithdrawApply::getWithdrawNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getAccountId() != null, FinWithdrawApply::getAccountId, safeQuery.getAccountId())
                .eq(safeQuery.getSubjectType() != null, FinWithdrawApply::getSubjectType,
                        safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinWithdrawApply::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getAuditStatus() != null, FinWithdrawApply::getAuditStatus,
                        safeQuery.getAuditStatus())
                .eq(safeQuery.getPayStatus() != null, FinWithdrawApply::getPayStatus, safeQuery.getPayStatus())
                .orderByDesc(FinWithdrawApply::getId);
        final Page<FinWithdrawApply> page = withdrawApplyMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(financeConvert::toWithdrawApplyDTO)
                .toList());
    }

    @Override
    public WithdrawApplyDTO getWithdrawApply(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现申请ID不能为空");
        }
        final FinWithdrawApply apply = withdrawApplyMapper.selectById(id);
        if (apply == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "提现申请不存在");
        }
        return financeConvert.toWithdrawApplyDTO(apply);
    }

    @Override
    @Transactional
    public WithdrawApplyDTO auditWithdraw(final Long id, final WithdrawAuditVO request) {
        if (id == null || request == null || request.getApproved() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现审核参数不完整");
        }
        final FinWithdrawApply apply = getApply(id);
        final Long targetStatus = Boolean.TRUE.equals(request.getApproved()) ? 20L : 30L;
        if (Objects.equals(apply.getAuditStatus(), targetStatus)) {
            return financeConvert.toWithdrawApplyDTO(apply);
        }
        if (!Objects.equals(apply.getAuditStatus(), 10L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前提现状态不能审核");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (targetStatus == 30L) {
            unfreezeAccount(getAccount(apply.getAccountId()), apply.getWithdrawAmount(), apply.getWithdrawNo(), now);
        }
        apply.setAuditStatus(targetStatus);
        apply.setAuditAccountId(request.getOperatorId());
        apply.setAuditTime(now);
        apply.setAuditRemark(StringUtils.hasText(request.getRemark())
                ? request.getRemark() : (targetStatus == 20L ? "审核通过" : "审核驳回"));
        apply.setUpdateTime(now);
        withdrawApplyMapper.updateById(apply);
        return financeConvert.toWithdrawApplyDTO(apply);
    }

    @Override
    @Transactional
    public WithdrawApplyDTO executeWithdraw(final Long id, final WithdrawPayVO request) {
        if (id == null || request == null || request.getSuccess() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现打款参数不完整");
        }
        final FinWithdrawApply apply = getApply(id);
        if (Objects.equals(apply.getPayStatus(), 30L)) {
            return financeConvert.toWithdrawApplyDTO(apply);
        }
        if (!Objects.equals(apply.getAuditStatus(), 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "提现审核未通过，不能打款");
        }
        if (!Objects.equals(apply.getPayStatus(), 10L)
                && !Objects.equals(apply.getPayStatus(), 20L)
                && !Objects.equals(apply.getPayStatus(), 40L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前打款状态不能执行");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(request.getSuccess())) {
            apply.setPayStatus(40L);
            apply.setAuditRemark(StringUtils.hasText(request.getFailReason())
                    ? request.getFailReason() : "渠道打款失败");
            apply.setUpdateTime(now);
            withdrawApplyMapper.updateById(apply);
            return financeConvert.toWithdrawApplyDTO(apply);
        }
        if (!StringUtils.hasText(request.getChannelPayNo())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "渠道打款流水号不能为空");
        }
        final FinAccount account = getAccount(apply.getAccountId());
        final BigDecimal frozen = zeroIfNull(account.getFrozenAmount());
        if (frozen.compareTo(apply.getWithdrawAmount()) < 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户冻结余额不足，不能完成打款");
        }
        account.setFrozenAmount(frozen.subtract(apply.getWithdrawAmount()));
        final BigDecimal available = zeroIfNull(account.getAvailableAmount());
        account.setUpdateTime(now);
        accountMapper.updateById(account);
        insertAccountFlow(account, 4L, 2L, apply.getWithdrawAmount(), available, available,
                apply.getWithdrawNo(), "提现成功 " + request.getChannelPayNo(), now);
        apply.setPayStatus(30L);
        apply.setUpdateTime(now);
        withdrawApplyMapper.updateById(apply);
        return financeConvert.toWithdrawApplyDTO(apply);
    }

    @Override
    public PageResult<DepositRecordDTO> pageDepositRecords(final DepositRecordQueryVO query) {
        final DepositRecordQueryVO safeQuery = query == null ? new DepositRecordQueryVO() : query;
        final LambdaQueryWrapper<FinDepositRecord> wrapper = new LambdaQueryWrapper<FinDepositRecord>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), FinDepositRecord::getDepositNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getAccountId() != null, FinDepositRecord::getAccountId, safeQuery.getAccountId())
                .eq(safeQuery.getSubjectType() != null, FinDepositRecord::getSubjectType,
                        safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinDepositRecord::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getStatus() != null, FinDepositRecord::getStatus, safeQuery.getStatus())
                .orderByDesc(FinDepositRecord::getId);
        final Page<FinDepositRecord> page = depositRecordMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(financeConvert::toDepositRecordDTO)
                .toList());
    }

    @Override
    public DepositRecordDTO getDepositRecord(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "押金记录ID不能为空");
        }
        final FinDepositRecord record = depositRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "押金记录不存在");
        }
        return financeConvert.toDepositRecordDTO(record);
    }

    private FinWithdrawApply getApply(final Long id) {
        final FinWithdrawApply apply = withdrawApplyMapper.selectById(id);
        if (apply == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "提现申请不存在");
        }
        return apply;
    }

    private FinAccount getAccount(final Long id) {
        final FinAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "财务账户不存在");
        }
        return account;
    }

    private void unfreezeAccount(final FinAccount account, final BigDecimal amount, final String withdrawNo,
            final LocalDateTime now) {
        final BigDecimal frozen = zeroIfNull(account.getFrozenAmount());
        if (frozen.compareTo(amount) < 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户冻结余额不足，不能驳回提现");
        }
        final BigDecimal available = zeroIfNull(account.getAvailableAmount());
        account.setFrozenAmount(frozen.subtract(amount));
        account.setAvailableAmount(available.add(amount));
        account.setUpdateTime(now);
        accountMapper.updateById(account);
        insertAccountFlow(account, 5L, 1L, amount, available, account.getAvailableAmount(), withdrawNo,
                "提现驳回解冻", now);
    }

    private void insertAccountFlow(final FinAccount account, final Long flowType, final Long direction,
            final BigDecimal amount, final BigDecimal beforeAmount, final BigDecimal afterAmount,
            final String bizNo, final String remark, final LocalDateTime now) {
        final FinAccountFlow flow = new FinAccountFlow();
        flow.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId());
        flow.setFlowNo("FLOW" + com.baomidou.mybatisplus.core.toolkit.IdWorker.getIdStr());
        flow.setAccountId(account.getId());
        flow.setSubjectType(account.getSubjectType());
        flow.setSubjectId(account.getSubjectId());
        flow.setFlowType(flowType);
        flow.setDirection(direction);
        flow.setAmount(amount);
        flow.setBeforeAmount(beforeAmount);
        flow.setAfterAmount(afterAmount);
        flow.setBizNo(bizNo);
        flow.setRemark(remark);
        flow.setCreateTime(now);
        flow.setUpdateTime(now);
        accountFlowMapper.insert(flow);
    }

    private BigDecimal zeroIfNull(final BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
