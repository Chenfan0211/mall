package com.mall.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.aftersale.dto.AfterSaleItemDTO;
import com.mall.api.user.vo.UserActionVO;
import com.mall.api.user.vo.UserAfterSaleApplyVO;
import com.mall.api.user.dto.UserReturnRecordDTO;
import com.mall.api.user.vo.UserAfterSaleQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.convert.UserConvert;
import com.mall.user.entity.AfsAfterSale;
import com.mall.user.entity.AfsAfterSaleItem;
import com.mall.user.entity.AfsReturnRecord;
import com.mall.user.entity.OrdOrder;
import com.mall.user.entity.OrdOrderItem;
import com.mall.user.mapper.AfsAfterSaleItemMapper;
import com.mall.user.mapper.AfsAfterSaleMapper;
import com.mall.user.mapper.AfsReturnRecordMapper;
import com.mall.user.mapper.OrdOrderItemMapper;
import com.mall.user.mapper.OrdOrderMapper;
import com.mall.user.service.UserAfterSaleService;
import com.mall.user.service.OrderItemAfterSaleGateway;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.dao.DuplicateKeyException;

@Service
@Transactional(readOnly = true)
public class UserAfterSaleServiceImpl extends UserReadSupport implements UserAfterSaleService {

    private static final Long AFTER_SALE_WAIT_AUDIT = 10L;
    private static final Long AFTER_SALE_PENDING = 10L;
    private static final Long AFTER_SALE_WAIT_RETURN = 20L;
    private static final Long AFTER_SALE_CANCELLED = 70L;
    private static final Long AFTER_SALE_NONE = 0L;
    private static final Long TRADE_PAID = 20L;
    private static final Long TRADE_COMPLETED = 50L;
    private static final Long FULFILL_WAIT_PURCHASE = 20L;
    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final AfsAfterSaleMapper afterSaleMapper;
    private final AfsAfterSaleItemMapper afterSaleItemMapper;
    private final AfsReturnRecordMapper returnRecordMapper;
    private final OrdOrderMapper orderMapper;
    private final OrdOrderItemMapper orderItemMapper;
    private final UserConvert userConvert;
    private final OrderItemAfterSaleGateway orderItemAfterSaleGateway;
    private final OutboxPublisher outboxPublisher;

    public UserAfterSaleServiceImpl(
            final AfsAfterSaleMapper afterSaleMapper,
            final AfsAfterSaleItemMapper afterSaleItemMapper,
            final AfsReturnRecordMapper returnRecordMapper,
            final OrdOrderMapper orderMapper,
            final OrdOrderItemMapper orderItemMapper,
            final UserConvert userConvert,
            final OrderItemAfterSaleGateway orderItemAfterSaleGateway,
            final OutboxPublisher outboxPublisher) {
        this.afterSaleMapper = afterSaleMapper;
        this.afterSaleItemMapper = afterSaleItemMapper;
        this.returnRecordMapper = returnRecordMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.userConvert = userConvert;
        this.orderItemAfterSaleGateway = orderItemAfterSaleGateway;
        this.outboxPublisher = outboxPublisher;
    }

    @Override
    public PageResult<AfterSaleDTO> pageAfterSales(final Long userId, final UserAfterSaleQueryVO query) {
        final UserAfterSaleQueryVO safeQuery = validateQuery(userId, query);
        final LambdaQueryWrapper<AfsAfterSale> wrapper = new LambdaQueryWrapper<AfsAfterSale>()
                .eq(AfsAfterSale::getUserId, userId)
                .and(StringUtils.hasText(safeQuery.getKeyword()), nested -> nested
                        .like(AfsAfterSale::getAfterSaleNo, safeQuery.getKeyword())
                        .or()
                        .like(AfsAfterSale::getOrderNo, safeQuery.getKeyword())
                        .or()
                        .like(AfsAfterSale::getApplyReason, safeQuery.getKeyword()))
                .eq(safeQuery.getAfterSaleType() != null, AfsAfterSale::getAfterSaleType,
                        safeQuery.getAfterSaleType())
                .eq(safeQuery.getStatus() != null, AfsAfterSale::getStatus, safeQuery.getStatus())
                .orderByDesc(AfsAfterSale::getId);
        return toPage(safeQuery, afterSaleMapper, wrapper, userConvert::toAfterSaleDTO);
    }

    @Override
    @Transactional
    public AfterSaleDTO applyAfterSale(final Long userId, final UserAfterSaleApplyVO request) {
        validateApplyRequest(userId, request);
        // Use the standard mapper query so the idempotency lookup participates in the
        // same MyBatis interceptor/tenant rules as the rest of this service. The
        // database unique key remains the final concurrency guard.
        final AfsAfterSale existing = afterSaleMapper.selectOne(new LambdaQueryWrapper<AfsAfterSale>()
                .eq(AfsAfterSale::getUserId, userId)
                .eq(AfsAfterSale::getIdempotentKey, request.getIdempotentKey())
                .eq(AfsAfterSale::getDeleted, 0)
                .last("LIMIT 1"));
        if (existing != null) {
            final AfsAfterSaleItem existingItem = afterSaleItemMapper.selectOne(new LambdaQueryWrapper<AfsAfterSaleItem>()
                    .eq(AfsAfterSaleItem::getAfterSaleId, existing.getId()));
            if (existingItem == null || !sameApplyFingerprint(existing, existingItem, request)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "幂等键已用于其他售后申请");
            }
            return userConvert.toAfterSaleDTO(existing);
        }
        final OrdOrderItem item = orderItemMapper.selectById(request.getOrderItemId());
        if (item == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单商品不存在");
        }
        final OrdOrder order = orderMapper.selectById(item.getOrderId());
        if (order == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        }
        if (!userId.equals(order.getUserId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能申请其他用户订单售后");
        }
        if (!Objects.equals(order.getTradeStatus(), TRADE_PAID) && !Objects.equals(order.getTradeStatus(),
                TRADE_COMPLETED)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前订单状态不能申请售后");
        }
        if (item.getFulfillStatus() == null || item.getFulfillStatus() < FULFILL_WAIT_PURCHASE) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品尚未进入履约，不能申请售后");
        }
        final Long remainQty = safeQty(item.getQty()) - safeQty(item.getRefundedQty());
        if (remainQty < request.getApplyQty()) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "申请数量超过可售后数量");
        }
        if (item.getSalePrice() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品价格异常，不能申请售后");
        }
        final BigDecimal maxRefundAmount = item.getSalePrice().multiply(BigDecimal.valueOf(request.getApplyQty()));
        if (request.getRefundAmount().compareTo(maxRefundAmount) > 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款金额不能超过商品可退金额");
        }
        final LocalDateTime now = LocalDateTime.now();
        final AfsAfterSale afterSale = buildAfterSale(order, request, now);
        // Claim the database idempotency key before the cross-domain reservation so a concurrent loser
        // cannot reserve the same quantity before the unique key rejects its request.
        try {
            afterSaleMapper.insert(afterSale);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "幂等键已用于其他售后申请");
        }
        orderItemAfterSaleGateway.reserve(afterSale.getId(), item.getId(), request.getApplyQty());
        insertAfterSaleItem(afterSale, item, request, now);
        insertReturnProofRecord(afterSale, item, request, now);
        enqueueReservationEvent("ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
                afterSale.getId(), item.getId(), request.getApplyQty(), now);
        return userConvert.toAfterSaleDTO(afterSale);
    }

    @Override
    public AfterSaleDTO getAfterSale(final Long id, final Long userId) {
        return userConvert.toAfterSaleDTO(loadUserAfterSale(id, userId));
    }

    @Override
    public List<AfterSaleItemDTO> listAfterSaleItems(final Long afterSaleId, final Long userId) {
        loadUserAfterSale(afterSaleId, userId);
        return afterSaleItemMapper.listAfterSaleItems(afterSaleId);
    }

    @Override
    public List<UserReturnRecordDTO> listReturnRecords(final Long afterSaleId, final Long userId) {
        loadUserAfterSale(afterSaleId, userId);
        return returnRecordMapper.selectList(new LambdaQueryWrapper<AfsReturnRecord>()
                        .eq(AfsReturnRecord::getAfterSaleId, afterSaleId)
                        .orderByDesc(AfsReturnRecord::getId))
                .stream()
                .map(userConvert::toReturnRecordDTO)
                .toList();
    }

    @Override
    @Transactional
    public Boolean cancelAfterSale(final Long id, final Long userId, final UserActionVO request) {
        if (request == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        final AfsAfterSale afterSale = loadUserAfterSale(id, userId);
        if (Objects.equals(afterSale.getStatus(), AFTER_SALE_CANCELLED)) {
            return true;
        }
        if (!Objects.equals(afterSale.getStatus(), AFTER_SALE_WAIT_AUDIT)
                && !Objects.equals(afterSale.getStatus(), AFTER_SALE_WAIT_RETURN)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前售后状态不能撤销");
        }
        final LocalDateTime now = LocalDateTime.now();
        afterSale.setStatus(AFTER_SALE_CANCELLED);
        prepareUpdate(afterSale, now);
        afterSaleMapper.updateById(afterSale);
        final List<AfsAfterSaleItem> items = afterSaleItemMapper.selectList(new LambdaQueryWrapper<AfsAfterSaleItem>()
                .eq(AfsAfterSaleItem::getAfterSaleId, afterSale.getId()));
        for (final AfsAfterSaleItem item : items) {
            enqueueReservationEvent("ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE",
                    afterSale.getId(), item.getOrderItemId(), item.getApplyQty(), now);
        }
        return true;
    }

    private void enqueueReservationEvent(final String eventType, final Long afterSaleId,
            final Long orderItemId, final Long qty, final LocalDateTime occurredAt) {
        final Map<String, Object> payload = new HashMap<>();
        payload.put("afterSaleId", afterSaleId);
        payload.put("orderItemId", orderItemId);
        payload.put("qty", qty);
        final String bizKey = afterSaleId + ":" + orderItemId;
        outboxPublisher.enqueue(new EventEnvelope(
                eventType + '-' + bizKey, null, bizKey, eventType, 1, occurredAt, payload));
    }

    private UserAfterSaleQueryVO validateQuery(final Long userId, final UserAfterSaleQueryVO query) {
        if (query == null || userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        return query;
    }

    private void validateApplyRequest(final Long userId, final UserAfterSaleApplyVO request) {
        if (request == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后申请不能为空");
        }
        if (userId == null || request.getOrderItemId() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID和订单商品ID不能为空");
        }
        if (!StringUtils.hasText(request.getIdempotentKey())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "幂等键不能为空");
        }
        if (request.getAfterSaleType() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后类型不能为空");
        }
        if (request.getApplyQty() == null || request.getApplyQty() <= 0L) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "申请数量必须大于0");
        }
        if (request.getRefundAmount() == null || request.getRefundAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款金额必须大于0");
        }
        if (!StringUtils.hasText(request.getApplyReason())) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "申请原因不能为空");
        }
    }

    private AfsAfterSale buildAfterSale(
            final OrdOrder order,
            final UserAfterSaleApplyVO request,
            final LocalDateTime now) {
        final AfsAfterSale afterSale = new AfsAfterSale();
        prepareCreate(afterSale, IdWorker.getId(), now);
        afterSale.setAfterSaleNo(buildNo(now));
        afterSale.setOrderId(order.getId());
        afterSale.setOrderNo(order.getOrderNo());
        afterSale.setUserId(order.getUserId());
        afterSale.setIdempotentKey(request.getIdempotentKey());
        afterSale.setCityId(order.getCityId());
        afterSale.setStationId(order.getStationId());
        afterSale.setAfterSaleType(request.getAfterSaleType());
        afterSale.setStatus(AFTER_SALE_WAIT_AUDIT);
        afterSale.setApplyReason(request.getApplyReason());
        afterSale.setRefundAmount(request.getRefundAmount());
        afterSale.setResponsibilityType(null);
        afterSale.setReservationConfirmStatus(10L);
        afterSale.setReservationConfirmFailReason(null);
        afterSale.setReservationConfirmTime(null);
        return afterSale;
    }

    private void insertAfterSaleItem(
            final AfsAfterSale afterSale,
            final OrdOrderItem item,
            final UserAfterSaleApplyVO request,
            final LocalDateTime now) {
        final AfsAfterSaleItem afterSaleItem = new AfsAfterSaleItem();
        prepareCreate(afterSaleItem, IdWorker.getId(), now);
        afterSaleItem.setAfterSaleId(afterSale.getId());
        afterSaleItem.setOrderItemId(item.getId());
        afterSaleItem.setSkuId(item.getSkuId());
        afterSaleItem.setSupplierId(item.getSupplierId());
        afterSaleItem.setApplyQty(request.getApplyQty());
        afterSaleItem.setApprovedQty(0L);
        afterSaleItem.setRefundAmount(request.getRefundAmount());
        afterSaleItemMapper.insert(afterSaleItem);
    }

    private void insertReturnProofRecord(
            final AfsAfterSale afterSale,
            final OrdOrderItem item,
            final UserAfterSaleApplyVO request,
            final LocalDateTime now) {
        if (!StringUtils.hasText(request.getProofFileJson()) || "[]".equals(request.getProofFileJson().trim())) {
            return;
        }
        final AfsReturnRecord record = new AfsReturnRecord();
        prepareCreate(record, IdWorker.getId(), now);
        record.setReturnNo("RET" + now.format(NO_TIME_FORMATTER) + IdWorker.getIdStr());
        record.setAfterSaleId(afterSale.getId());
        record.setOrderItemId(item.getId());
        record.setSkuId(item.getSkuId());
        record.setStationId(afterSale.getStationId());
        record.setWarehouseId(item.getWarehouseId());
        record.setReturnQty(request.getApplyQty());
        record.setReturnStatus(10L);
        record.setProofFileJson(request.getProofFileJson());
        returnRecordMapper.insert(record);
    }

    private String buildNo(final LocalDateTime now) {
        return "AFS" + now.format(NO_TIME_FORMATTER) + IdWorker.getIdStr();
    }

    private Long safeQty(final Long qty) {
        return qty == null ? 0L : qty;
    }

    private boolean sameApplyFingerprint(final AfsAfterSale existing, final AfsAfterSaleItem existingItem,
            final UserAfterSaleApplyVO request) {
        final BigDecimal recordedRefundAmount = existingItem.getRefundAmount() != null
                ? existingItem.getRefundAmount() : existing.getRefundAmount();
        return Objects.equals(existing.getAfterSaleType(), request.getAfterSaleType())
                && Objects.equals(existingItem.getOrderItemId(), request.getOrderItemId())
                && Objects.equals(existingItem.getApplyQty(), request.getApplyQty())
                && recordedRefundAmount != null
                && recordedRefundAmount.compareTo(request.getRefundAmount()) == 0;
    }

    private AfsAfterSale loadUserAfterSale(final Long id, final Long userId) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID不能为空");
        }
        if (userId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户ID不能为空");
        }
        final AfsAfterSale afterSale = afterSaleMapper.selectById(id);
        if (afterSale == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "售后单不存在");
        }
        if (!userId.equals(afterSale.getUserId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能查看其他用户售后单");
        }
        return afterSale;
    }
}
