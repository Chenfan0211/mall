package com.mall.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.finance.dto.DepositRecordDTO;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.api.finance.command.WithdrawApplyCommand;
import com.mall.api.finance.vo.DepositRecordQueryVO;
import com.mall.api.finance.vo.WithdrawApplyQueryVO;
import com.mall.api.finance.vo.WithdrawAuditVO;
import com.mall.api.finance.vo.WithdrawPayVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.audit.OperationAuditEventFactory;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.MallLoginUser;
import com.mall.finance.convert.FinanceConvert;
import com.mall.finance.entity.FinDepositRecord;
import com.mall.finance.entity.FinAccount;
import com.mall.finance.entity.FinAccountFlow;
import com.mall.finance.entity.FinWithdrawApply;
import com.mall.finance.mapper.FinAccountFlowMapper;
import com.mall.finance.mapper.FinAccountMapper;
import com.mall.finance.mapper.FinDepositRecordMapper;
import com.mall.finance.mapper.FinWithdrawApplyMapper;
import com.mall.finance.security.WithdrawAccountCipher;
import com.mall.finance.service.WithdrawService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;

@Service
@Transactional(readOnly = true)
public class WithdrawServiceImpl implements WithdrawService {

    private final FinWithdrawApplyMapper withdrawApplyMapper;
    private final FinDepositRecordMapper depositRecordMapper;
    private final FinAccountMapper accountMapper;
    private final FinAccountFlowMapper accountFlowMapper;
    private final FinanceConvert financeConvert;
    private final WithdrawAccountCipher withdrawAccountCipher;
    private final OutboxPublisher outboxPublisher;
    @Value("${mall.finance.payout-enabled:false}")
    private boolean payoutEnabled;
    @Value("${spring.profiles.active:test}")
    private String activeProfile = "test";

    public WithdrawServiceImpl(
            final FinWithdrawApplyMapper withdrawApplyMapper,
            final FinDepositRecordMapper depositRecordMapper,
            final FinAccountMapper accountMapper,
            final FinAccountFlowMapper accountFlowMapper,
            final FinanceConvert financeConvert,
            final WithdrawAccountCipher withdrawAccountCipher,
            final OutboxPublisher outboxPublisher) {
        this.withdrawApplyMapper = withdrawApplyMapper;
        this.depositRecordMapper = depositRecordMapper;
        this.accountMapper = accountMapper;
        this.accountFlowMapper = accountFlowMapper;
        this.financeConvert = financeConvert;
        this.withdrawAccountCipher = withdrawAccountCipher;
        this.outboxPublisher = outboxPublisher;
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
                .map(this::toMaskedWithdrawDTO)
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
        return toMaskedWithdrawDTO(apply);
    }

    @Override
    @Transactional
    public WithdrawApplyDTO applyWithdraw(final WithdrawApplyCommand command) {
        validateApplyCommand(command);
        final Subject subject = currentSubject();
        final FinWithdrawApply existing = withdrawApplyMapper.selectBySubjectAndIdempotentKey(
                subject.subjectType(), subject.subjectId(), command.getIdempotentKey());
        if (existing != null) {
            return toMaskedWithdrawDTO(existing);
        }
        final FinAccount account = getAccountForSubject(subject);
        final LocalDateTime now = LocalDateTime.now();
        final FinWithdrawApply apply = new FinWithdrawApply();
        apply.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId());
        apply.setWithdrawNo("WD" + com.baomidou.mybatisplus.core.toolkit.IdWorker.getIdStr());
        apply.setAccountId(account.getId());
        apply.setSubjectType(subject.subjectType());
        apply.setSubjectId(subject.subjectId());
        apply.setWithdrawAmount(command.getWithdrawAmount());
        apply.setReceiveAccountName(command.getReceiveAccountName());
        apply.setReceiveAccountNo(maskAccountNo(command.getReceiveAccountNo()));
        apply.setReceiveAccountCipher(withdrawAccountCipher.encrypt(command.getReceiveAccountNo()));
        apply.setReceiveAccountLast4(lastFour(command.getReceiveAccountNo()));
        apply.setKeyVersion("v1");
        apply.setIdempotentKey(command.getIdempotentKey());
        apply.setAuditStatus(10L);
        apply.setPayStatus(10L);
        apply.setCreateTime(now);
        apply.setUpdateTime(now);
        try {
            withdrawApplyMapper.insert(apply);
        } catch (DuplicateKeyException ex) {
            final FinWithdrawApply replay = withdrawApplyMapper.selectBySubjectAndIdempotentKey(
                    subject.subjectType(), subject.subjectId(), command.getIdempotentKey());
            if (replay != null) {
                return toMaskedWithdrawDTO(replay);
            }
            throw ex;
        }
        if (accountMapper.freezeAvailableAmount(subject.subjectType(), subject.subjectId(),
                command.getWithdrawAmount(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户可用余额不足或已冻结，不能申请提现");
        }
        insertAccountFlow(account, 3L, 2L, command.getWithdrawAmount(),
                zeroIfNull(account.getAvailableAmount()), zeroIfNull(account.getAvailableAmount())
                        .subtract(command.getWithdrawAmount()),
                apply.getWithdrawNo(), "提现申请冻结", now);
        outboxPublisher.enqueue(OperationAuditEventFactory.success(
                "station:withdraw:apply", "WITHDRAW", apply.getWithdrawNo(), "NONE", "WAIT_AUDIT",
                command.getIdempotentKey(), "提现申请冻结"));
        return toMaskedWithdrawDTO(apply);
    }

    @Override
    @Transactional
    public WithdrawApplyDTO cancelWithdraw(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现申请ID不能为空");
        }
        final Subject subject = currentSubject();
        final FinWithdrawApply apply = getApply(id);
        ensureOwnedBySubject(apply, subject);
        if (Objects.equals(apply.getAuditStatus(), 40L)) {
            return toMaskedWithdrawDTO(apply);
        }
        if (!Objects.equals(apply.getAuditStatus(), 10L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "只有待审核提现申请才能撤回");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (withdrawApplyMapper.cancelPending(id, now, "申请人撤回", now) != 1) {
            final FinWithdrawApply current = getApplyForUpdate(id);
            if (Objects.equals(current.getAuditStatus(), 40L)) {
                return toMaskedWithdrawDTO(current);
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "提现申请状态已变更");
        }
        final FinAccount account = getAccountForSubject(subject);
        unfreezeAccount(account, apply.getWithdrawAmount(), apply.getWithdrawNo(), now);
        apply.setAuditStatus(40L);
        apply.setAuditTime(now);
        apply.setAuditRemark("申请人撤回");
        return toMaskedWithdrawDTO(apply);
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
            return toMaskedWithdrawDTO(apply);
        }
        if (!Objects.equals(apply.getAuditStatus(), 10L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前提现状态不能审核");
        }
        final LocalDateTime now = LocalDateTime.now();
        final Long auditAccountId = currentAccountId();
        final String auditRemark = StringUtils.hasText(request.getRemark())
                ? request.getRemark() : (targetStatus == 20L ? "审核通过" : "审核驳回");
        if (withdrawApplyMapper.compareAndSetAuditStatus(id, 10L, targetStatus, auditAccountId, now,
                auditRemark, now) != 1) {
            return resolveConcurrentAudit(id, targetStatus);
        }
        apply.setAuditStatus(targetStatus);
        apply.setAuditAccountId(auditAccountId);
        apply.setAuditTime(now);
        apply.setAuditRemark(auditRemark);
        apply.setUpdateTime(now);
        if (targetStatus == 30L) {
            unfreezeAccount(getAccount(apply.getAccountId()), apply.getWithdrawAmount(), apply.getWithdrawNo(), now);
        }
        return toMaskedWithdrawDTO(apply);
    }

    @Override
    @Transactional
    public WithdrawApplyDTO executeWithdraw(final Long id, final WithdrawPayVO request) {
        if (id == null || request == null || request.getSuccess() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现打款参数不完整");
        }
        if (!payoutEnabled && !"test".equalsIgnoreCase(activeProfile)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "代付渠道未配置，生产环境暂不支持打款");
        }
        final FinWithdrawApply apply = getApply(id);
        final Long targetPayStatus = Boolean.TRUE.equals(request.getSuccess()) ? 30L : 40L;
        if (Objects.equals(apply.getPayStatus(), targetPayStatus)) {
            return toMaskedWithdrawDTO(apply);
        }
        if (!Objects.equals(apply.getAuditStatus(), 20L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "提现审核未通过，不能打款");
        }
        if (!Objects.equals(apply.getPayStatus(), 10L)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前打款状态不能执行");
        }
        final LocalDateTime now = LocalDateTime.now();
        if (!Boolean.TRUE.equals(request.getSuccess())) {
            if (withdrawApplyMapper.compareAndSetPayStatus(id, 10L, 40L, request.getChannelPayNo(),
                    StringUtils.hasText(request.getFailReason()) ? request.getFailReason() : "渠道打款失败", now) != 1) {
                return resolveConcurrentPayment(id, targetPayStatus);
            }
            apply.setPayStatus(40L);
            apply.setChannelPayNo(request.getChannelPayNo());
            apply.setPayFailReason(StringUtils.hasText(request.getFailReason())
                    ? request.getFailReason() : "渠道打款失败");
            apply.setUpdateTime(now);
            return toMaskedWithdrawDTO(apply);
        }
        if (!StringUtils.hasText(request.getChannelPayNo())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "渠道打款流水号不能为空");
        }
        if (withdrawApplyMapper.compareAndSetPayStatus(id, 10L, 20L, null, null, now) != 1) {
            return resolveConcurrentPayment(id, targetPayStatus);
        }
        apply.setPayStatus(20L);
        apply.setUpdateTime(now);
        final FinAccount account = getAccount(apply.getAccountId());
        final BigDecimal frozen = zeroIfNull(account.getFrozenAmount());
        if (frozen.compareTo(apply.getWithdrawAmount()) < 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户冻结余额不足，不能完成打款");
        }
        final BigDecimal available = zeroIfNull(account.getAvailableAmount());
        if (accountMapper.consumeFrozenAmount(account.getId(), apply.getWithdrawAmount(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户冻结余额不足，不能完成打款");
        }
        account.setFrozenAmount(frozen.subtract(apply.getWithdrawAmount()));
        insertAccountFlow(account, 4L, 2L, apply.getWithdrawAmount(), available, available,
                apply.getWithdrawNo(), "提现成功 " + request.getChannelPayNo(), now);
        if (withdrawApplyMapper.compareAndSetPayStatus(id, 20L, 30L, request.getChannelPayNo(), null, now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "提现打款状态已变更");
        }
        apply.setPayStatus(30L);
        apply.setChannelPayNo(request.getChannelPayNo());
        apply.setPayFailReason(null);
        apply.setUpdateTime(now);
        return toMaskedWithdrawDTO(apply);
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

    private Long currentAccountId() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser loginUser)
                || loginUser.getAccountId() == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "未获取到登录账号");
        }
        return loginUser.getAccountId();
    }

    private Subject currentSubject() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser loginUser)
                || loginUser.getSubjectType() == null || loginUser.getSubjectId() == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "未获取到登录主体");
        }
        return new Subject(loginUser.getSubjectType(), loginUser.getSubjectId());
    }

    private void ensureOwnedBySubject(final FinWithdrawApply apply, final Subject subject) {
        if (!Objects.equals(apply.getSubjectType(), subject.subjectType())
                || !Objects.equals(apply.getSubjectId(), subject.subjectId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "无权操作其他主体的提现申请");
        }
    }

    private WithdrawApplyDTO resolveConcurrentAudit(final Long id, final Long targetStatus) {
        final FinWithdrawApply current = getApplyForUpdate(id);
        if (Objects.equals(current.getAuditStatus(), targetStatus)) {
            return toMaskedWithdrawDTO(current);
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "提现审核结果已变更");
    }

    private WithdrawApplyDTO resolveConcurrentPayment(final Long id, final Long targetStatus) {
        final FinWithdrawApply current = getApplyForUpdate(id);
        if (Objects.equals(current.getPayStatus(), targetStatus)) {
            return toMaskedWithdrawDTO(current);
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "提现打款结果已变更");
    }

    private FinAccount getAccount(final Long id) {
        final FinAccount account = accountMapper.selectById(id);
        if (account == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "财务账户不存在");
        }
        return account;
    }

    private FinAccount getAccountForSubject(final Subject subject) {
        final FinAccount account = accountMapper.selectOne(new LambdaQueryWrapper<FinAccount>()
                .eq(FinAccount::getSubjectType, subject.subjectType())
                .eq(FinAccount::getSubjectId, subject.subjectId()));
        if (account == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "财务账户不存在");
        }
        return account;
    }

    private FinWithdrawApply getApplyForUpdate(final Long id) {
        final FinWithdrawApply apply = withdrawApplyMapper.selectByIdForUpdate(id);
        if (apply == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "提现申请不存在");
        }
        return apply;
    }

    private void unfreezeAccount(final FinAccount account, final BigDecimal amount, final String withdrawNo,
            final LocalDateTime now) {
        final BigDecimal frozen = zeroIfNull(account.getFrozenAmount());
        if (frozen.compareTo(amount) < 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户冻结余额不足，不能驳回提现");
        }
        final BigDecimal available = zeroIfNull(account.getAvailableAmount());
        if (accountMapper.unfreezeAvailableAmount(account.getId(), amount, now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "账户冻结余额不足，不能驳回提现");
        }
        account.setFrozenAmount(frozen.subtract(amount));
        account.setAvailableAmount(available.add(amount));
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

    private void validateApplyCommand(final WithdrawApplyCommand command) {
        if (command == null || command.getWithdrawAmount() == null
                || command.getWithdrawAmount().compareTo(BigDecimal.ZERO) <= 0
                || !StringUtils.hasText(command.getReceiveAccountName())
                || !StringUtils.hasText(command.getReceiveAccountNo())
                || !StringUtils.hasText(command.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现申请参数不完整");
        }
    }

    private WithdrawApplyDTO toMaskedWithdrawDTO(final FinWithdrawApply apply) {
        final WithdrawApplyDTO dto = financeConvert.toWithdrawApplyDTO(apply);
        if (dto == null) {
            return null;
        }
        if (StringUtils.hasText(apply.getReceiveAccountNo()) && apply.getReceiveAccountNo().contains("*")) {
            dto.setReceiveAccountNo(apply.getReceiveAccountNo());
        } else if (StringUtils.hasText(apply.getReceiveAccountCipher())) {
            dto.setReceiveAccountNo(maskAccountNo(withdrawAccountCipher.decrypt(apply.getReceiveAccountCipher())));
        } else {
            dto.setReceiveAccountNo(maskAccountNo(withdrawAccountCipher.decrypt(apply.getReceiveAccountNo())));
        }
        return dto;
    }

    private String lastFour(final String accountNo) {
        if (!StringUtils.hasText(accountNo)) {
            return accountNo;
        }
        final int visibleLength = Math.min(4, accountNo.length());
        return accountNo.substring(accountNo.length() - visibleLength);
    }

    private String maskAccountNo(final String accountNo) {
        if (!StringUtils.hasText(accountNo)) {
            return accountNo;
        }
        final int visibleLength = Math.min(4, accountNo.length());
        return "*".repeat(Math.max(0, accountNo.length() - visibleLength))
                + accountNo.substring(accountNo.length() - visibleLength);
    }

    private record Subject(Long subjectType, Long subjectId) { }
}
