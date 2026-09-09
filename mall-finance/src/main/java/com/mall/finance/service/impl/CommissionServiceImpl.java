package com.mall.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.finance.dto.CommissionDetailDTO;
import com.mall.api.finance.dto.SplitFlowDTO;
import com.mall.api.finance.vo.CommissionDetailQueryVO;
import com.mall.api.finance.vo.SplitFlowQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.finance.convert.FinanceConvert;
import com.mall.finance.entity.FinCommissionDetail;
import com.mall.finance.entity.FinSplitFlow;
import com.mall.finance.mapper.FinCommissionDetailMapper;
import com.mall.finance.mapper.FinSplitFlowMapper;
import com.mall.finance.mapper.FinAccountMapper;
import com.mall.finance.mapper.FinAccountFlowMapper;
import com.mall.finance.service.CommissionService;
import com.mall.finance.service.OrderItemSnapshotGateway;
import com.mall.finance.entity.FinAccount;
import com.mall.finance.entity.FinAccountFlow;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class CommissionServiceImpl implements CommissionService {

    private final FinCommissionDetailMapper commissionDetailMapper;
    private final FinSplitFlowMapper splitFlowMapper;
    private final FinanceConvert financeConvert;
    private final FinAccountMapper accountMapper;
    private final FinAccountFlowMapper accountFlowMapper;
    private final OrderItemSnapshotGateway orderItemSnapshotGateway;

    public CommissionServiceImpl(
            final FinCommissionDetailMapper commissionDetailMapper,
            final FinSplitFlowMapper splitFlowMapper,
            final FinanceConvert financeConvert) {
        this(commissionDetailMapper, splitFlowMapper, financeConvert, null, null, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CommissionServiceImpl(
            final FinCommissionDetailMapper commissionDetailMapper,
            final FinSplitFlowMapper splitFlowMapper,
            final FinanceConvert financeConvert,
            final FinAccountMapper accountMapper,
            final FinAccountFlowMapper accountFlowMapper,
            final OrderItemSnapshotGateway orderItemSnapshotGateway) {
        this.commissionDetailMapper = commissionDetailMapper;
        this.splitFlowMapper = splitFlowMapper;
        this.financeConvert = financeConvert;
        this.accountMapper = accountMapper;
        this.accountFlowMapper = accountFlowMapper;
        this.orderItemSnapshotGateway = orderItemSnapshotGateway;
    }

    @Override
    public PageResult<CommissionDetailDTO> pageCommissionDetails(final CommissionDetailQueryVO query) {
        final CommissionDetailQueryVO safeQuery = query == null ? new CommissionDetailQueryVO() : query;
        final LambdaQueryWrapper<FinCommissionDetail> wrapper = new LambdaQueryWrapper<FinCommissionDetail>()
                .like(StringUtils.hasText(safeQuery.getKeyword()), FinCommissionDetail::getCommissionNo,
                        safeQuery.getKeyword())
                .eq(safeQuery.getOrderId() != null, FinCommissionDetail::getOrderId, safeQuery.getOrderId())
                .eq(safeQuery.getOrderItemId() != null, FinCommissionDetail::getOrderItemId,
                        safeQuery.getOrderItemId())
                .eq(safeQuery.getSubjectType() != null, FinCommissionDetail::getSubjectType,
                        safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinCommissionDetail::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getSupplierId() != null, FinCommissionDetail::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getStationId() != null, FinCommissionDetail::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getStatus() != null, FinCommissionDetail::getStatus, safeQuery.getStatus())
                .orderByDesc(FinCommissionDetail::getId);
        final Page<FinCommissionDetail> page = commissionDetailMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(financeConvert::toCommissionDetailDTO)
                .toList());
    }

    @Override
    public CommissionDetailDTO getCommissionDetail(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "佣金明细ID不能为空");
        }
        final FinCommissionDetail detail = commissionDetailMapper.selectById(id);
        if (detail == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "佣金明细不存在");
        }
        return financeConvert.toCommissionDetailDTO(detail);
    }

    @Override
    public PageResult<SplitFlowDTO> pageSplitFlows(final SplitFlowQueryVO query) {
        final SplitFlowQueryVO safeQuery = query == null ? new SplitFlowQueryVO() : query;
        final LambdaQueryWrapper<FinSplitFlow> wrapper = new LambdaQueryWrapper<FinSplitFlow>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(FinSplitFlow::getSplitNo, safeQuery.getKeyword())
                        .or()
                        .like(FinSplitFlow::getIdempotentKey, safeQuery.getKeyword()))
                .eq(safeQuery.getCommissionId() != null, FinSplitFlow::getCommissionId,
                        safeQuery.getCommissionId())
                .eq(safeQuery.getOrderId() != null, FinSplitFlow::getOrderId, safeQuery.getOrderId())
                .eq(safeQuery.getSubjectType() != null, FinSplitFlow::getSubjectType, safeQuery.getSubjectType())
                .eq(safeQuery.getSubjectId() != null, FinSplitFlow::getSubjectId, safeQuery.getSubjectId())
                .eq(safeQuery.getSplitStatus() != null, FinSplitFlow::getSplitStatus, safeQuery.getSplitStatus())
                .orderByDesc(FinSplitFlow::getId);
        final Page<FinSplitFlow> page = splitFlowMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(financeConvert::toSplitFlowDTO)
                .toList());
    }

    @Override
    public SplitFlowDTO getSplitFlow(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "分账流水ID不能为空");
        }
        final FinSplitFlow splitFlow = splitFlowMapper.selectById(id);
        if (splitFlow == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "分账流水不存在");
        }
        return financeConvert.toSplitFlowDTO(splitFlow);
    }

    @Override
    @Transactional
    public int clawbackByOrderItem(final Long orderId, final Long orderItemId, final Long refundQty,
            final BigDecimal refundAmount, final String refundNo, final String idempotentKey) {
        if (orderItemId == null || refundQty == null || refundQty <= 0 || refundAmount == null
                || refundAmount.compareTo(BigDecimal.ZERO) <= 0 || !StringUtils.hasText(refundNo)
                || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款扣回参数不完整");
        }
        final String clawbackKey = refundNo + ":" + orderItemId;
        if (!clawbackKey.equals(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "佣金扣回幂等键不匹配");
        }
        if (accountMapper == null || accountFlowMapper == null || orderItemSnapshotGateway == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "财务账户命令组件未配置");
        }
        final OrderItemSnapshotGateway.Snapshot orderItem = orderItemSnapshotGateway.getOrderItem(orderItemId);
        if (orderItem == null || orderItem.qty() == null || orderItem.qty() <= 0
                || orderId != null && !Objects.equals(orderId, orderItem.orderId())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品快照不一致，佣金扣回可重试");
        }
        final List<FinCommissionDetail> details = commissionDetailMapper.selectForClawback(orderId, orderItemId);
        if (details.isEmpty()) {
            return 0;
        }
        final LocalDateTime now = LocalDateTime.now();
        int changed = 0;
        for (final FinCommissionDetail detail : details) {
            final BigDecimal amount = detail.getCommissionAmount();
            if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "佣金金额异常，禁止扣回");
            }
            if (clawbackKey.equals(detail.getLastClawbackKey())) {
                changed++;
                continue;
            }
            final long clawedBackQty = detail.getClawedBackQty() == null ? 0L : detail.getClawedBackQty();
            if (clawedBackQty + refundQty > orderItem.qty()) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "累计退款数量超过订单商品可退款数量");
            }
            final String readableFlowBizNo = "REFUND_CLAWBACK:" + clawbackKey + ":" + detail.getCommissionNo();
            final String flowBizNo = stableFlowBizNo(readableFlowBizNo);
            final FinAccountFlow existingFlow = accountFlowMapper.selectOne(new LambdaQueryWrapper<FinAccountFlow>()
                    .eq(FinAccountFlow::getBizNo, flowBizNo));
            if (existingFlow != null) {
                changed++;
                continue;
            }
            if (Objects.equals(detail.getStatus(), 40L)) {
                continue;
            }
            final BigDecimal clawedBackAmount = detail.getClawedBackAmount() == null
                    ? BigDecimal.ZERO.setScale(4) : detail.getClawedBackAmount();
            final BigDecimal remaining = amount.subtract(clawedBackAmount);
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "佣金已全部扣回");
            }
            BigDecimal clawbackAmount = amount.divide(BigDecimal.valueOf(orderItem.qty()), 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(refundQty)).setScale(4, RoundingMode.HALF_UP);
            if (clawedBackQty + refundQty == orderItem.qty()) {
                clawbackAmount = remaining;
            }
            if (clawbackAmount.compareTo(remaining) > 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "累计扣回金额超过已分账佣金");
            }
            final FinAccount account = findAccount(detail);
            if (account == null) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "佣金主体账户不存在");
            }
            final BigDecimal available = account.getAvailableAmount() == null
                    ? BigDecimal.ZERO : account.getAvailableAmount();
            if (available.compareTo(clawbackAmount) < 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "账户余额不足，佣金扣回进入异常");
            }
            if (accountMapper.decreaseAvailableAmount(account.getId(), clawbackAmount, now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "账户余额已变更，佣金扣回可重试");
            }
            account.setAvailableAmount(available.subtract(clawbackAmount));
            account.setUpdateTime(now);
            final FinAccountFlow flow = new FinAccountFlow();
            flow.setId(IdWorker.getId());
            flow.setFlowNo("FLOW" + IdWorker.getIdStr());
            flow.setAccountId(account.getId());
            flow.setSubjectType(account.getSubjectType());
            flow.setSubjectId(account.getSubjectId());
            flow.setFlowType(2L);
            flow.setDirection(2L);
            flow.setAmount(clawbackAmount);
            flow.setBeforeAmount(available);
            flow.setAfterAmount(account.getAvailableAmount());
            flow.setBizNo(flowBizNo);
            flow.setRemark("退款成功扣回佣金，业务键:" + readableFlowBizNo);
            flow.setCreateTime(now);
            flow.setUpdateTime(now);
            flow.setDeleted(0L);
            accountFlowMapper.insert(flow);
            detail.setClawedBackQty(clawedBackQty + refundQty);
            detail.setClawedBackAmount(clawedBackAmount.add(clawbackAmount));
            detail.setLastClawbackKey(clawbackKey);
            if (detail.getClawedBackQty() == orderItem.qty()
                    || detail.getClawedBackAmount().compareTo(amount) == 0) {
                detail.setStatus(40L);
            }
            detail.setUpdateTime(now);
            commissionDetailMapper.updateById(detail);
            changed++;
        }
        return changed;
    }

    @Override
    @Transactional
    public int settleCompletedOrder(final Long orderId, final String idempotentKey) {
        if (orderId == null || !StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单分账参数不完整");
        }
        if (accountMapper == null || accountFlowMapper == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "财务账户命令组件未配置");
        }
        final List<FinCommissionDetail> details = commissionDetailMapper.selectForSettlement(orderId);
        int changed = 0;
        final LocalDateTime now = LocalDateTime.now();
        for (final FinCommissionDetail detail : details) {
            final BigDecimal amount = detail.getCommissionAmount();
            if (amount == null || amount.signum() <= 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "佣金金额异常，分账可重试");
            }
            final String key = idempotentKey + ":" + detail.getId();
            final FinSplitFlow existing = splitFlowMapper.selectOne(new LambdaQueryWrapper<FinSplitFlow>()
                    .eq(FinSplitFlow::getIdempotentKey, key));
            if (existing != null) {
                changed++;
                continue;
            }
            final FinAccount account = findAccount(detail);
            if (account == null) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "分账主体账户不存在");
            }
            if (accountMapper.increaseAvailableAmount(account.getId(), amount, now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "分账账户状态异常，可重试");
            }
            final FinAccountFlow flow = new FinAccountFlow();
            flow.setId(IdWorker.getId());
            flow.setFlowNo("FLOW" + IdWorker.getIdStr());
            flow.setAccountId(account.getId());
            flow.setSubjectType(account.getSubjectType());
            flow.setSubjectId(account.getSubjectId());
            flow.setFlowType(1L);
            flow.setDirection(1L);
            flow.setAmount(amount);
            flow.setBeforeAmount(account.getAvailableAmount() == null ? BigDecimal.ZERO : account.getAvailableAmount());
            flow.setAfterAmount(flow.getBeforeAmount().add(amount));
            flow.setBizNo(key);
            flow.setRemark("订单完成佣金分账:" + orderId);
            flow.setCreateTime(now); flow.setUpdateTime(now); flow.setDeleted(0L);
            accountFlowMapper.insert(flow);

            final FinSplitFlow split = new FinSplitFlow();
            split.setId(IdWorker.getId());
            split.setSplitNo("SPLIT" + IdWorker.getIdStr());
            split.setCommissionId(detail.getId());
            split.setOrderId(orderId);
            split.setSubjectType(detail.getSubjectType());
            split.setSubjectId(detail.getSubjectId());
            split.setSplitAmount(amount);
            split.setSplitStatus(30L);
            split.setIdempotentKey(key);
            split.setCreateTime(now); split.setUpdateTime(now); split.setDeleted(0L);
            splitFlowMapper.insert(split);
            detail.setStatus(30L);
            detail.setUpdateTime(now);
            commissionDetailMapper.updateById(detail);
            changed++;
        }
        return changed;
    }

    @Override
    @Transactional
    public int retryFailedSplits(final String idempotentKey) {
        if (!StringUtils.hasText(idempotentKey)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "分账重试幂等键不能为空");
        }
        if (accountMapper == null || accountFlowMapper == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "财务账户命令组件未配置");
        }
        final List<FinSplitFlow> failedSplits = splitFlowMapper.selectFailedForRetry(200);
        int recovered = 0;
        for (final FinSplitFlow split : failedSplits) {
            final LocalDateTime now = LocalDateTime.now();
            if (splitFlowMapper.claimFailedForRetry(split.getId(), idempotentKey, now) != 1) {
                continue;
            }
            final FinCommissionDetail detail = commissionDetailMapper.selectById(split.getCommissionId());
            if (detail == null) {
                throw new BusinessException(CommonErrorCode.NOT_FOUND, "失败分账对应佣金明细不存在");
            }
            final BigDecimal amount = split.getSplitAmount();
            if (amount == null || amount.signum() <= 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "失败分账金额异常");
            }
            final String flowBizNo = stableFlowBizNo("SPLIT:" + split.getIdempotentKey());
            final FinAccountFlow existingFlow = accountFlowMapper.selectOne(new LambdaQueryWrapper<FinAccountFlow>()
                    .eq(FinAccountFlow::getBizNo, flowBizNo)
                    .eq(FinAccountFlow::getFlowType, 1L));
            if (existingFlow == null) {
                final FinAccount account = findAccount(detail);
                if (account == null) {
                    throw new BusinessException(CommonErrorCode.NOT_FOUND, "分账主体账户不存在");
                }
                if (accountMapper.increaseAvailableAmount(account.getId(), amount, now) != 1) {
                    throw new BusinessException(CommonErrorCode.CONFLICT, "分账账户状态异常，可重试");
                }
                final BigDecimal beforeAmount = account.getAvailableAmount() == null
                        ? BigDecimal.ZERO : account.getAvailableAmount();
                final FinAccountFlow flow = new FinAccountFlow();
                flow.setId(IdWorker.getId());
                flow.setFlowNo("FLOW" + IdWorker.getIdStr());
                flow.setAccountId(account.getId());
                flow.setSubjectType(account.getSubjectType());
                flow.setSubjectId(account.getSubjectId());
                flow.setFlowType(1L);
                flow.setDirection(1L);
                flow.setAmount(amount);
                flow.setBeforeAmount(beforeAmount);
                flow.setAfterAmount(beforeAmount.add(amount));
                flow.setBizNo(flowBizNo);
                flow.setRemark("失败分账原单重试:" + split.getSplitNo());
                flow.setCreateTime(now);
                flow.setUpdateTime(now);
                flow.setDeleted(0L);
                accountFlowMapper.insert(flow);
            }
            if (splitFlowMapper.markRetrySuccess(split.getId(), now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "分账重试状态已变化");
            }
            detail.setStatus(30L);
            detail.setUpdateTime(now);
            commissionDetailMapper.updateById(detail);
            recovered++;
        }
        return recovered;
    }

    private FinAccount findAccount(final FinCommissionDetail detail) {
        final LambdaQueryWrapper<FinAccount> query = new LambdaQueryWrapper<FinAccount>()
                .eq(FinAccount::getSubjectType, detail.getSubjectType());
        if (detail.getSubjectId() == null) {
            query.isNull(FinAccount::getSubjectId);
        } else {
            query.eq(FinAccount::getSubjectId, detail.getSubjectId());
        }
        return accountMapper.selectOne(query);
    }

    private String stableFlowBizNo(final String readableFlowBizNo) {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(readableFlowBizNo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256不可用", ex);
        }
    }
}
