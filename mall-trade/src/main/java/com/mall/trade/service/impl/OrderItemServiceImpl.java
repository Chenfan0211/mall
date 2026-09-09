package com.mall.trade.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.api.trade.vo.OrderItemQueryVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.page.PageResult;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.convert.TradeConvert;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.entity.OrdOrderItemAfterSaleReservation;
import com.mall.trade.entity.OrdOrderItemRefundRecord;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.mapper.OrdOrderItemAfterSaleReservationMapper;
import com.mall.trade.mapper.OrdOrderItemRefundRecordMapper;
import com.mall.trade.enums.OrderItemAfterSaleReservationStatus;
import com.mall.trade.service.OrderItemService;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderItemServiceImpl implements OrderItemService {

    private static final Duration TEMPORARY_RESERVATION_LEASE = Duration.ofMinutes(15);
    private static final Long RESERVATION_TEMPORARY =
            OrderItemAfterSaleReservationStatus.TEMPORARY.getCode();
    private static final Long RESERVATION_CONFIRMED =
            OrderItemAfterSaleReservationStatus.CONFIRMED.getCode();
    private static final Long RESERVATION_CONSUMED =
            OrderItemAfterSaleReservationStatus.CONSUMED.getCode();
    private static final Long RESERVATION_RELEASED =
            OrderItemAfterSaleReservationStatus.RELEASED.getCode();
    private static final Long RESERVATION_EXPIRED =
            OrderItemAfterSaleReservationStatus.EXPIRED.getCode();

    private final OrdOrderItemMapper orderItemMapper;
    private final TradeConvert tradeConvert;
    private final OrdOrderItemAfterSaleReservationMapper reservationMapper;
    private final OrdOrderItemRefundRecordMapper refundRecordMapper;

    public OrderItemServiceImpl(final OrdOrderItemMapper orderItemMapper, final TradeConvert tradeConvert,
            final OrdOrderItemAfterSaleReservationMapper reservationMapper,
            final OrdOrderItemRefundRecordMapper refundRecordMapper) {
        this.orderItemMapper = orderItemMapper;
        this.tradeConvert = tradeConvert;
        this.reservationMapper = reservationMapper;
        this.refundRecordMapper = refundRecordMapper;
    }

    @Override
    public PageResult<OrderItemDTO> pageOrderItems(final OrderItemQueryVO query) {
        final OrderItemQueryVO safeQuery = query == null ? new OrderItemQueryVO() : query;
        final LambdaQueryWrapper<OrdOrderItem> wrapper = new LambdaQueryWrapper<OrdOrderItem>()
                .eq(safeQuery.getOrderId() != null, OrdOrderItem::getOrderId, safeQuery.getOrderId())
                .eq(safeQuery.getPeriodId() != null, OrdOrderItem::getPeriodId, safeQuery.getPeriodId())
                .eq(safeQuery.getProductId() != null, OrdOrderItem::getProductId, safeQuery.getProductId())
                .eq(safeQuery.getSkuId() != null, OrdOrderItem::getSkuId, safeQuery.getSkuId())
                .eq(safeQuery.getSupplierId() != null, OrdOrderItem::getSupplierId, safeQuery.getSupplierId())
                .eq(safeQuery.getWarehouseId() != null, OrdOrderItem::getWarehouseId, safeQuery.getWarehouseId())
                .eq(safeQuery.getCityId() != null, OrdOrderItem::getCityId, safeQuery.getCityId())
                .eq(safeQuery.getStationId() != null, OrdOrderItem::getStationId, safeQuery.getStationId())
                .eq(safeQuery.getFulfillStatus() != null, OrdOrderItem::getFulfillStatus,
                        safeQuery.getFulfillStatus())
                .eq(safeQuery.getAfterSaleStatus() != null, OrdOrderItem::getAfterSaleStatus,
                        safeQuery.getAfterSaleStatus())
                .orderByDesc(OrdOrderItem::getId);
        final Page<OrdOrderItem> page = orderItemMapper.selectPage(
                Page.of(safeQuery.getPageNum(), safeQuery.getPageSize()), wrapper);
        return PageResult.of(page.getTotal(), page.getRecords().stream().map(tradeConvert::toOrderItemDTO).toList());
    }

    @Override
    public OrderItemDTO getOrderItem(final Long id) {
        if (id == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单商品ID不能为空");
        }
        final OrdOrderItem orderItem = orderItemMapper.selectById(id);
        if (orderItem == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单商品不存在");
        }
        return tradeConvert.toOrderItemDTO(orderItem);
    }

    @Override
    @Transactional
    public Boolean reserveAfterSaleQty(final Long afterSaleId, final Long orderItemId, final Long qty) {
        validateAfterSaleCommand(afterSaleId, orderItemId, qty);
        final OrdOrderItemAfterSaleReservation existing =
                reservationMapper.selectByAfterSaleAndOrderItemForUpdate(afterSaleId, orderItemId);
        if (existing != null) {
            requireSameReservation(existing, qty);
            if (Objects.equals(existing.getReservationStatus(), RESERVATION_TEMPORARY)
                    || Objects.equals(existing.getReservationStatus(), RESERVATION_CONFIRMED)
                    || Objects.equals(existing.getReservationStatus(), RESERVATION_CONSUMED)) {
                return true;
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用已释放，不能复用");
        }
        final LocalDateTime now = LocalDateTime.now();
        final OrdOrderItemAfterSaleReservation reservation = new OrdOrderItemAfterSaleReservation();
        reservation.setId(IdWorker.getId());
        reservation.setAfterSaleId(afterSaleId);
        reservation.setOrderItemId(orderItemId);
        reservation.setReservedQty(qty);
        reservation.setReservationStatus(RESERVATION_TEMPORARY);
        reservation.setExpiresAt(now.plus(TEMPORARY_RESERVATION_LEASE));
        reservation.setCreateTime(now);
        reservation.setUpdateTime(now);
        reservation.setDeleted(0L);
        try {
            reservationMapper.insert(reservation);
        } catch (DuplicateKeyException ex) {
            final OrdOrderItemAfterSaleReservation concurrent =
                    reservationMapper.selectByAfterSaleAndOrderItemForUpdate(afterSaleId, orderItemId);
            if (concurrent != null) {
                requireSameReservation(concurrent, qty);
                return true;
            }
            throw ex;
        }
        if (orderItemMapper.reserveAfterSaleQty(orderItemId, qty, now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "申请数量超过订单商品剩余可售后数量");
        }
        return true;
    }

    @Override
    @Transactional
    public Boolean confirmAfterSaleQty(final Long afterSaleId, final Long orderItemId, final Long qty) {
        validateAfterSaleCommand(afterSaleId, orderItemId, qty);
        final OrdOrderItemAfterSaleReservation reservation =
                reservationMapper.selectByAfterSaleAndOrderItemForUpdate(afterSaleId, orderItemId);
        if (reservation == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量临时占用不存在");
        }
        requireSameReservation(reservation, qty);
        final Long status = reservation.getReservationStatus();
        if (Objects.equals(status, RESERVATION_CONFIRMED)
                || Objects.equals(status, RESERVATION_CONSUMED)
                || Objects.equals(status, RESERVATION_RELEASED)) {
            return true;
        }
        final LocalDateTime now = LocalDateTime.now();
        if (Objects.equals(status, RESERVATION_TEMPORARY)) {
            if (reservationMapper.markConfirmed(reservation.getId(), now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用确认状态已变更");
            }
            return true;
        }
        if (Objects.equals(status, RESERVATION_EXPIRED)) {
            if (orderItemMapper.reserveAfterSaleQty(orderItemId, qty, now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "过期售后占用重新确认时数量不足");
            }
            if (reservationMapper.markConfirmedFromExpired(reservation.getId(), now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "过期售后占用确认状态已变更");
            }
            return true;
        }
        throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用状态不能确认");
    }

    @Override
    @Transactional
    public Boolean releaseAfterSaleQty(final Long afterSaleId, final Long orderItemId) {
        if (afterSaleId == null || orderItemId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单ID和订单商品ID不能为空");
        }
        final OrdOrderItemAfterSaleReservation reservation =
                reservationMapper.selectByAfterSaleAndOrderItemForUpdate(afterSaleId, orderItemId);
        if (reservation == null || Objects.equals(reservation.getReservationStatus(), RESERVATION_RELEASED)
                || Objects.equals(reservation.getReservationStatus(), RESERVATION_CONSUMED)) {
            return true;
        }
        final LocalDateTime now = LocalDateTime.now();
        if (Objects.equals(reservation.getReservationStatus(), RESERVATION_EXPIRED)) {
            if (reservationMapper.markReleasedFromExpired(reservation.getId(), now) != 1) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "过期售后数量占用状态已变更");
            }
            return true;
        }
        if (!Objects.equals(reservation.getReservationStatus(), RESERVATION_TEMPORARY)
                && !Objects.equals(reservation.getReservationStatus(), RESERVATION_CONFIRMED)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用状态不能释放");
        }
        if (reservationMapper.markReleased(reservation.getId(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用状态已变更");
        }
        if (orderItemMapper.releaseAfterSaleQty(orderItemId, reservation.getReservedQty(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品售后数量占用释放失败");
        }
        return true;
    }

    @Override
    @Transactional
    public Boolean recordRefundSuccess(final Long afterSaleId, final Long orderItemId,
            final Long refundQty, final String refundNo) {
        validateAfterSaleCommand(afterSaleId, orderItemId, refundQty);
        if (!org.springframework.util.StringUtils.hasText(refundNo)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款单号不能为空");
        }
        final OrdOrderItemRefundRecord existing =
                refundRecordMapper.selectByRefundNoAndOrderItemId(refundNo, orderItemId);
        if (existing != null) {
            requireSameRefund(existing, afterSaleId, refundQty);
            return true;
        }
        final OrdOrderItemAfterSaleReservation reservation =
                reservationMapper.selectByAfterSaleAndOrderItemForUpdate(afterSaleId, orderItemId);
        if (reservation == null || !Objects.equals(reservation.getReservationStatus(), RESERVATION_CONFIRMED)
                || !Objects.equals(reservation.getReservedQty(), refundQty)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品没有足够的活动售后数量占用");
        }
        final LocalDateTime now = LocalDateTime.now();
        final OrdOrderItemRefundRecord record = new OrdOrderItemRefundRecord();
        record.setId(IdWorker.getId());
        record.setRefundNo(refundNo);
        record.setAfterSaleId(afterSaleId);
        record.setOrderItemId(orderItemId);
        record.setRefundQty(refundQty);
        record.setCreateTime(now);
        record.setUpdateTime(now);
        record.setDeleted(0L);
        try {
            refundRecordMapper.insert(record);
        } catch (DuplicateKeyException ex) {
            final OrdOrderItemRefundRecord concurrent =
                    refundRecordMapper.selectByRefundNoAndOrderItemId(refundNo, orderItemId);
            if (concurrent != null) {
                requireSameRefund(concurrent, afterSaleId, refundQty);
                return true;
            }
            throw ex;
        }
        if (orderItemMapper.consumeReservedQty(orderItemId, refundQty, now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品退款数量超过可退款数量");
        }
        if (reservationMapper.markConsumed(reservation.getId(), refundNo, now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用状态已变更");
        }
        return true;
    }

    @Override
    @Transactional
    public Boolean releaseOneExpiredAfterSaleReservation() {
        final LocalDateTime now = LocalDateTime.now();
        final OrdOrderItemAfterSaleReservation reservation = reservationMapper.selectOneExpiredForUpdate(now);
        if (reservation == null) {
            return false;
        }
        if (reservationMapper.markExpired(reservation.getId(), reservation.getExpiresAt(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "临时售后数量占用过期状态已变更");
        }
        if (orderItemMapper.releaseAfterSaleQty(
                reservation.getOrderItemId(), reservation.getReservedQty(), now) != 1) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "过期售后数量占用释放失败");
        }
        return true;
    }

    private void validateAfterSaleCommand(final Long afterSaleId, final Long orderItemId, final Long qty) {
        if (afterSaleId == null || orderItemId == null || qty == null || qty <= 0) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "售后单、订单商品和数量不能为空");
        }
    }

    private void requireSameReservation(final OrdOrderItemAfterSaleReservation reservation, final Long qty) {
        if (!Objects.equals(reservation.getReservedQty(), qty)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "售后数量占用幂等键已绑定其他数量");
        }
    }

    private void requireSameRefund(final OrdOrderItemRefundRecord record, final Long afterSaleId,
            final Long refundQty) {
        if (!Objects.equals(record.getAfterSaleId(), afterSaleId)
                || !Objects.equals(record.getRefundQty(), refundQty)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "退款单号已绑定其他订单商品退款指纹");
        }
    }
}
