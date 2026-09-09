package com.mall.aftersale.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.aftersale.convert.AfterSaleConvert;
import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.aftersale.entity.AfsAfterSaleItem;
import com.mall.aftersale.entity.AfsAuditLog;
import com.mall.aftersale.mapper.AfsAfterSaleItemMapper;
import com.mall.aftersale.mapper.AfsAfterSaleMapper;
import com.mall.aftersale.mapper.AfsAuditLogMapper;
import com.mall.aftersale.service.AfterSaleService;
import com.mall.aftersale.service.PaymentRefundGateway;
import com.mall.api.aftersale.dto.AfterSaleAuditLogDTO;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.aftersale.vo.AfterSaleQueryVO;
import com.mall.api.aftersale.vo.AfterSaleRefundVO;
import com.mall.api.aftersale.vo.AfterSaleReservationReceiptVO;
import com.mall.common.domain.BaseEntity;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.MallLoginUser;
import java.util.List;
import java.util.Objects;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class AfterSaleServiceImpl implements AfterSaleService {

    private static final Long AFTER_SALE_WAIT_AUDIT = 10L;
    private static final Long AFTER_SALE_WAIT_RETURN = 20L;
    private static final Long AFTER_SALE_WAIT_REFUND = 30L;
    private static final Long AFTER_SALE_REFUND_PROCESSING = 35L;
    private static final Long AFTER_SALE_REFUND_SUCCESS = 40L;
    private static final Long AFTER_SALE_REFUND_FAILED = 50L;
    private static final Long AFTER_SALE_REJECTED = 60L;
    private static final Long AFTER_SALE_CANCELLED = 70L;
    private static final Long RESERVATION_CONFIRM_PENDING = 10L;
    private static final Long RESERVATION_CONFIRMED = 20L;
    private static final Long RESERVATION_CONFIRM_FAILED = 30L;
    private static final Long AUDIT_ACTION_APPROVE = 1L;
    private static final Long AUDIT_ACTION_REJECT = 2L;

    private final AfsAfterSaleMapper afterSaleMapper;
    private final AfsAfterSaleItemMapper afterSaleItemMapper;
    private final AfsAuditLogMapper auditLogMapper;
    private final AfterSaleConvert afterSaleConvert;
    private final PaymentRefundGateway paymentRefundGateway;
    private final OutboxPublisher outboxPublisher;

    @org.springframework.beans.factory.annotation.Autowired
    public AfterSaleServiceImpl(
            final AfsAfterSaleMapper afterSaleMapper,
            final AfsAfterSaleItemMapper afterSaleItemMapper,
            final AfsAuditLogMapper auditLogMapper,
            final AfterSaleConvert afterSaleConvert,
            final PaymentRefundGateway paymentRefundGateway,
            final OutboxPublisher outboxPublisher) {
        this.afterSaleMapper = afterSaleMapper;
        this.afterSaleItemMapper = afterSaleItemMapper;
        this.auditLogMapper = auditLogMapper;
        this.afterSaleConvert = afterSaleConvert;
        this.paymentRefundGateway = paymentRefundGateway;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    public PageResult<AfterSaleDTO> pageAfterSales(final AfterSaleQueryVO query) {
        final AfterSaleQueryVO safeQuery = query == null ? new AfterSaleQueryVO() : query;
        final LambdaQueryWrapper<AfsAfterSale> wrapper = new LambdaQueryWrapper<AfsAfterSale>()
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(AfsAfterSale::getAfterSaleNo, safeQuery.getKeyword())
                        .or()
                        .like(AfsAfterSale::getOrderNo, safeQuery.getKeyword()))
                .eq(safeQuery.getOrderId() != null, AfsAfterSale::getOrderId, safeQuery.getOrderId())
                .eq(StringUtils.hasText(safeQuery.getOrderNo()), AfsAfterSale::getOrderNo, safeQuery.getOrderNo())
                .eq(safeQuery.getUserId() != null, AfsAfterSale::getUserId, safeQuery.getUserId())
                .eq(safeQuery.getCityId() != null, AfsAfterSale::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, AfsAfterSale::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getAfterSaleType() != null, AfsAfterSale::getAfterSaleType,
                        safeQuery.getAfterSaleType())
                .eq(safeQuery.getStatus() != null, AfsAfterSale::getStatus, safeQuery.getStatus())
                .eq(safeQuery.getResponsibilityType() != null, AfsAfterSale::getResponsibilityType,
                        safeQuery.getResponsibilityType())
                .orderByDesc(AfsAfterSale::getId);
        final Page<AfsAfterSale> page = afterSaleMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream()
                .map(afterSaleConvert::toAfterSaleDTO)
                .toList());
    }

    @Override
    public AfterSaleDTO getAfterSale(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    @Override
    public List<AfterSaleAuditLogDTO> listAuditLogs(final Long afterSaleId) {
        if (afterSaleId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        final LambdaQueryWrapper<AfsAuditLog> wrapper = new LambdaQueryWrapper<AfsAuditLog>()
                .eq(AfsAuditLog::getAfterSaleId, afterSaleId)
                .orderByAsc(AfsAuditLog::getCreateTime)
                .orderByAsc(AfsAuditLog::getId);
        return auditLogMapper.selectList(wrapper).stream()
                .map(afterSaleConvert::toAfterSaleAuditLogDTO)
                .toList();
    }

    @Override
    @Transactional
    public AfterSaleDTO approveAfterSale(final Long id) {
        return auditAfterSale(id, true);
    }

    @Override
    @Transactional
    public AfterSaleDTO rejectAfterSale(final Long id) {
        return auditAfterSale(id, false);
    }

    @Override
    @Transactional
    public AfterSaleDTO requestRefund(final Long id, final AfterSaleRefundVO request) {
        return transitionRefund(id, request, AFTER_SALE_WAIT_REFUND,
                "退款请求已提交支付域", false);
    }

    @Override
    @Transactional
    public AfterSaleDTO retryRefund(final Long id, final AfterSaleRefundVO request) {
        return transitionRefund(id, request, AFTER_SALE_REFUND_FAILED,
                "退款失败重试已提交支付域", true);
    }

    @Override
    @Transactional
    public AfterSaleDTO markRefundResult(final Long id, final String refundNo, final boolean success,
            final String failReason) {
        if (id == null || !StringUtils.hasText(refundNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后ID和退款单号不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        if (!Objects.equals(afterSale.getCurrentRefundNo(), refundNo)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款单号与当前售后退款不匹配");
        }
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_REFUND_SUCCESS)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        final Long next = success ? AFTER_SALE_REFUND_SUCCESS : AFTER_SALE_REFUND_FAILED;
        if (!canReceiveRefundResult(afterSale.getStatus(), success)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前售后状态不能接收退款结果");
        }
        final Long before = afterSale.getStatus();
        final LocalDateTime now = LocalDateTime.now();
        if (afterSaleMapper.compareAndSetRefundStatus(id, before, next, refundNo, now) != 1) {
            return resolveConcurrentRefundResult(id, refundNo, success);
        }
        afterSale.setStatus(next);
        prepareUpdate(afterSale, now);
        insertRefundResultAudit(id, refundNo, success, failReason, before, next, now);
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    @Override
    @Transactional
    public AfterSaleDTO recordReservationReceipt(final Long id,
            final AfterSaleReservationReceiptVO request) {
        validateReservationReceipt(id, request);
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        final AfsAfterSaleItem item = afterSaleItemMapper.selectOne(new LambdaQueryWrapper<AfsAfterSaleItem>()
                .eq(AfsAfterSaleItem::getAfterSaleId, id)
                .eq(AfsAfterSaleItem::getOrderItemId, request.getOrderItemId()));
        if (item == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "回执订单商品不属于当前售后单");
        }
        final Long current = afterSale.getReservationConfirmStatus();
        final Long next = Boolean.TRUE.equals(request.getConfirmed())
                ? RESERVATION_CONFIRMED : RESERVATION_CONFIRM_FAILED;
        if (Objects.equals(current, RESERVATION_CONFIRMED) || Objects.equals(current, next)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        if (!Objects.equals(current, RESERVATION_CONFIRM_PENDING)
                && !Objects.equals(current, RESERVATION_CONFIRM_FAILED)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用确认状态非法");
        }
        final LocalDateTime now = LocalDateTime.now();
        final String failReason = Boolean.TRUE.equals(request.getConfirmed()) ? null : request.getFailReason();
        if (afterSaleMapper.compareAndSetReservationConfirmStatus(id, current, next, failReason, now) != 1) {
            return resolveConcurrentReservationReceipt(id, next);
        }
        afterSale.setReservationConfirmStatus(next);
        afterSale.setReservationConfirmFailReason(failReason);
        afterSale.setReservationConfirmTime(Objects.equals(next, RESERVATION_CONFIRMED) ? now : null);
        prepareUpdate(afterSale, now);
        insertReservationReceiptAudit(afterSale, current, next, request, now);
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    private Long currentAccountIdOrSystem() {
        try {
            return currentAccountId();
        } catch (BusinessException ignored) {
            return 0L;
        }
    }

    private AfterSaleDTO transitionRefund(final Long id, final AfterSaleRefundVO request,
            final Long expectedStatus, final String reason, final boolean retry) {
        if (id == null || request == null || !StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后ID和幂等键不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        requireReservationConfirmed(afterSale);
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_REFUND_SUCCESS)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        if (!Objects.equals(afterSale.getStatus(), expectedStatus)) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    retry ? "只有退款失败的售后单才能重试" : "当前售后状态不能发起退款");
        }
        if (!retry) {
            final AfsAfterSaleItem item = afterSaleItemMapper.selectOne(new LambdaQueryWrapper<AfsAfterSaleItem>()
                    .eq(AfsAfterSaleItem::getAfterSaleId, id)
                    .eq(AfsAfterSaleItem::getOrderItemId, request.getOrderItemId()));
            if (item == null || safeQty(item.getApprovedQty()) <= 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "售后商品退款数量不可用");
            }
            if (item.getRefundAmount() == null || item.getRefundAmount().signum() <= 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "售后商品退款金额不可用");
            }
            request.setRefundQty(item.getApprovedQty());
            request.setRefundAmount(item.getRefundAmount());
        }
        final LocalDateTime now = LocalDateTime.now();
        final Long beforeStatus = afterSale.getStatus();
        if (afterSaleMapper.compareAndSetStatus(id, beforeStatus, AFTER_SALE_REFUND_PROCESSING, now) != 1) {
            return resolveConcurrentRefundRequest(id, retry);
        }
        afterSale.setStatus(AFTER_SALE_REFUND_PROCESSING);
        prepareUpdate(afterSale, now);
        final String refundNo = paymentRefundGateway == null ? null
                : (retry ? paymentRefundGateway.retryRefund(afterSale, request)
                        : paymentRefundGateway.createRefund(afterSale, request));
        if (!StringUtils.hasText(refundNo)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付域未返回有效退款单号");
        }
        if (afterSaleMapper.bindRefundNoIfProcessing(id, refundNo, now) != 1) {
            return resolveConcurrentRefundRequest(id, retry);
        }
        afterSale.setCurrentRefundNo(refundNo);
        final AfsAuditLog auditLog = new AfsAuditLog();
        prepareCreate(auditLog, IdWorker.getId(), now);
        auditLog.setAfterSaleId(id);
        auditLog.setAuditAction(approveActionForRefund(retry));
        auditLog.setBeforeStatus(beforeStatus);
        auditLog.setAfterStatus(afterSale.getStatus());
        auditLog.setAuditAccountId(currentAccountId());
        auditLog.setAuditReason(reason + "，幂等键：" + request.getIdempotentKey());
        auditLogMapper.insert(auditLog);
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    private Long approveActionForRefund(final boolean retry) {
        return retry ? 4L : 3L;
    }

    private AfterSaleDTO auditAfterSale(final Long id, final boolean approve) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        requireReservationConfirmed(afterSale);
        final Long currentStatus = afterSale.getStatus();
        if (approve && isApprovedStatus(currentStatus)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        if (!approve && Objects.equals(currentStatus, AFTER_SALE_REJECTED)) {
            return afterSaleConvert.toAfterSaleDTO(afterSale);
        }
        if (!Objects.equals(currentStatus, AFTER_SALE_WAIT_AUDIT)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, approve ? "当前售后状态不能审核通过" : "当前售后状态不能驳回");
        }

        final Long nextStatus = approve ? resolveApprovedStatus(afterSale.getAfterSaleType()) : AFTER_SALE_REJECTED;
        final LocalDateTime now = LocalDateTime.now();
        if (afterSaleMapper.compareAndSetStatus(id, currentStatus, nextStatus, now) != 1) {
            return resolveConcurrentAudit(id, approve);
        }
        afterSale.setStatus(nextStatus);
        prepareUpdate(afterSale, now);
        final List<AfsAfterSaleItem> items = afterSaleItemMapper.selectList(new LambdaQueryWrapper<AfsAfterSaleItem>()
                .eq(AfsAfterSaleItem::getAfterSaleId, id)
                .orderByAsc(AfsAfterSaleItem::getId));
        for (final AfsAfterSaleItem item : items) {
            item.setApprovedQty(approve ? safeQty(item.getApplyQty()) : 0L);
            prepareUpdate(item, now);
            afterSaleItemMapper.updateById(item);
            if (!approve) {
                enqueueReservationRelease(afterSale.getId(), item.getOrderItemId(), item.getApplyQty(), now);
            }
        }
        final AfsAuditLog auditLog = new AfsAuditLog();
        prepareCreate(auditLog, IdWorker.getId(), now);
        auditLog.setAfterSaleId(afterSale.getId());
        auditLog.setAuditAction(approve ? AUDIT_ACTION_APPROVE : AUDIT_ACTION_REJECT);
        auditLog.setBeforeStatus(currentStatus);
        auditLog.setAfterStatus(nextStatus);
        auditLog.setAuditAccountId(currentAccountId());
        auditLog.setAuditReason(approve ? "审核通过" : "审核驳回");
        auditLogMapper.insert(auditLog);
        if (approve) {
            final Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("afterSaleId", afterSale.getId());
            payload.put("afterSaleNo", afterSale.getAfterSaleNo());
            payload.put("orderId", afterSale.getOrderId());
            payload.put("status", nextStatus);
            outboxPublisher.enqueue(new EventEnvelope(
                    "AFTERSALE_APPROVED-" + afterSale.getId(), null,
                    StringUtils.hasText(afterSale.getAfterSaleNo())
                            ? afterSale.getAfterSaleNo() : String.valueOf(afterSale.getId()),
                    "AFTERSALE_APPROVED", 1, now, payload));
        }
        return afterSaleConvert.toAfterSaleDTO(afterSale);
    }

    private void enqueueReservationRelease(final Long afterSaleId, final Long orderItemId,
            final Long qty, final LocalDateTime occurredAt) {
        final Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("afterSaleId", afterSaleId);
        payload.put("orderItemId", orderItemId);
        payload.put("qty", qty);
        final String eventType = "ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE";
        final String bizKey = afterSaleId + ":" + orderItemId;
        outboxPublisher.enqueue(new EventEnvelope(
                eventType + '-' + bizKey, null, bizKey, eventType, 1, occurredAt, payload));
    }

    private AfterSaleDTO resolveConcurrentAudit(final Long id, final boolean approve) {
        final AfsAfterSale current = afterSaleMapper.selectByIdForUpdate(id);
        if (current == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        if ((approve && isApprovedStatus(current.getStatus()))
                || (!approve && Objects.equals(current.getStatus(), AFTER_SALE_REJECTED))) {
            return afterSaleConvert.toAfterSaleDTO(current);
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, approve ? "售后审批结果已变更" : "售后驳回结果已变更");
    }

    private AfterSaleDTO resolveConcurrentRefundRequest(final Long id, final boolean retry) {
        final AfsAfterSale current = afterSaleMapper.selectByIdForUpdate(id);
        if (current == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        if (Objects.equals(current.getStatus(), AFTER_SALE_REFUND_PROCESSING)
                || Objects.equals(current.getStatus(), AFTER_SALE_REFUND_SUCCESS)) {
            return afterSaleConvert.toAfterSaleDTO(current);
        }
        throw new BusinessException(CommonErrorCode.CONFLICT,
                retry ? "退款重试状态已变更" : "退款请求状态已变更");
    }

    private AfterSaleDTO resolveConcurrentRefundResult(final Long id, final String refundNo, final boolean success) {
        final AfsAfterSale current = afterSaleMapper.selectByIdForUpdate(id);
        if (current == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        if (!Objects.equals(current.getCurrentRefundNo(), refundNo)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款单号与当前售后退款不匹配");
        }
        if (Objects.equals(current.getStatus(), AFTER_SALE_REFUND_SUCCESS)
                || Objects.equals(current.getStatus(), success ? AFTER_SALE_REFUND_SUCCESS : AFTER_SALE_REFUND_FAILED)) {
            return afterSaleConvert.toAfterSaleDTO(current);
        }
        if (success && Objects.equals(current.getStatus(), AFTER_SALE_REFUND_FAILED)) {
            final LocalDateTime now = LocalDateTime.now();
            if (afterSaleMapper.compareAndSetRefundStatus(id, AFTER_SALE_REFUND_FAILED,
                    AFTER_SALE_REFUND_SUCCESS, refundNo, now) == 1) {
                current.setStatus(AFTER_SALE_REFUND_SUCCESS);
                prepareUpdate(current, now);
                insertRefundResultAudit(id, refundNo, true, null, AFTER_SALE_REFUND_FAILED,
                        AFTER_SALE_REFUND_SUCCESS, now);
                return afterSaleConvert.toAfterSaleDTO(current);
            }
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "退款结果状态已变更");
    }

    private AfterSaleDTO resolveConcurrentReservationReceipt(final Long id, final Long requestedStatus) {
        final AfsAfterSale current = afterSaleMapper.selectByIdForUpdate(id);
        if (current == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        if (Objects.equals(current.getReservationConfirmStatus(), RESERVATION_CONFIRMED)
                || Objects.equals(current.getReservationConfirmStatus(), requestedStatus)) {
            return afterSaleConvert.toAfterSaleDTO(current);
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用确认结果已变更");
    }

    private void validateReservationReceipt(final Long id, final AfterSaleReservationReceiptVO request) {
        if (id == null || request == null || request.getConfirmed() == null
                || request.getOrderItemId() == null || request.getOrderItemId() <= 0
                || !StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后回执参数不完整");
        }
        if (!Boolean.TRUE.equals(request.getConfirmed()) && !StringUtils.hasText(request.getFailReason())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "占用确认失败原因不能为空");
        }
    }

    private void requireReservationConfirmed(final AfsAfterSale afterSale) {
        if (!Objects.equals(afterSale.getReservationConfirmStatus(), RESERVATION_CONFIRMED)) {
            final String reason = StringUtils.hasText(afterSale.getReservationConfirmFailReason())
                    ? "：" + afterSale.getReservationConfirmFailReason() : "";
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用尚未确认" + reason);
        }
    }

    private void insertReservationReceiptAudit(final AfsAfterSale afterSale, final Long before,
            final Long next, final AfterSaleReservationReceiptVO request, final LocalDateTime now) {
        final AfsAuditLog log = new AfsAuditLog();
        prepareCreate(log, IdWorker.getId(), now);
        log.setAfterSaleId(afterSale.getId());
        log.setAuditAction(Objects.equals(next, RESERVATION_CONFIRMED) ? 7L : 8L);
        log.setBeforeStatus(afterSale.getStatus());
        log.setAfterStatus(afterSale.getStatus());
        log.setAuditAccountId(currentAccountIdOrSystem());
        log.setAuditReason("数量占用确认状态 " + before + " -> " + next + "，幂等键："
                + request.getIdempotentKey()
                + (StringUtils.hasText(request.getFailReason()) ? "，原因：" + request.getFailReason() : ""));
        auditLogMapper.insert(log);
    }

    private void insertRefundResultAudit(final Long id, final String refundNo, final boolean success,
            final String failReason, final Long before, final Long next, final LocalDateTime now) {
        final AfsAuditLog log = new AfsAuditLog();
        prepareCreate(log, IdWorker.getId(), now);
        log.setAfterSaleId(id);
        log.setAuditAction(success ? 5L : 6L);
        log.setBeforeStatus(before);
        log.setAfterStatus(next);
        log.setAuditAccountId(currentAccountIdOrSystem());
        log.setAuditReason((success ? "退款成功：" : "退款失败：") + refundNo
                + (StringUtils.hasText(failReason) ? "，" + failReason : ""));
        auditLogMapper.insert(log);
    }

    private boolean canReceiveRefundResult(final Long status, final boolean success) {
        if (success) {
            return Objects.equals(status, AFTER_SALE_REFUND_PROCESSING)
                    || Objects.equals(status, AFTER_SALE_WAIT_REFUND)
                    || Objects.equals(status, AFTER_SALE_REFUND_FAILED);
        }
        return Objects.equals(status, AFTER_SALE_REFUND_PROCESSING)
                || Objects.equals(status, AFTER_SALE_WAIT_REFUND);
    }

    private boolean isApprovedStatus(final Long status) {
        return Objects.equals(status, AFTER_SALE_WAIT_RETURN)
                || Objects.equals(status, AFTER_SALE_WAIT_REFUND)
                || Objects.equals(status, AFTER_SALE_REFUND_SUCCESS)
                || Objects.equals(status, AFTER_SALE_REFUND_FAILED);
    }

    private Long resolveApprovedStatus(final Long afterSaleType) {
        if (Objects.equals(afterSaleType, 1L)) {
            return AFTER_SALE_WAIT_REFUND;
        }
        if (Objects.equals(afterSaleType, 2L)) {
            return AFTER_SALE_WAIT_RETURN;
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "售后类型不支持审核通过");
    }

    private Long currentAccountId() {
        final Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof MallLoginUser loginUser)
                || loginUser.getAccountId() == null) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "未获取到登录账号");
        }
        return loginUser.getAccountId();
    }

    private Long safeQty(final Long qty) {
        return qty == null ? 0L : qty;
    }

    private void prepareCreate(final BaseEntity entity, final Long id, final LocalDateTime now) {
        entity.setId(id);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(0L);
    }

    private void prepareUpdate(final BaseEntity entity, final LocalDateTime now) {
        entity.setUpdateTime(now);
    }
}
