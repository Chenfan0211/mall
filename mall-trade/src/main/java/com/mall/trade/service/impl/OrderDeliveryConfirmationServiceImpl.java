package com.mall.trade.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.OutboxPublisher;
import com.mall.common.audit.OperationAuditEventFactory;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.entity.OrdOrder;
import com.mall.trade.entity.OrdOrderItem;
import com.mall.trade.entity.OrdOrderStatusLog;
import com.mall.trade.entity.OrdPickupConfirmRecord;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.mapper.OrdOrderMapper;
import com.mall.trade.mapper.OrdOrderStatusLogMapper;
import com.mall.trade.mapper.OrdPickupConfirmRecordMapper;
import com.mall.trade.service.DeliveryStationSnapshotGateway;
import com.mall.trade.service.OrderDeliveryConfirmationService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Trade 是订单商品履约、订单完成与完成事件的唯一写者。 */
@Service
public class OrderDeliveryConfirmationServiceImpl implements OrderDeliveryConfirmationService {
    private static final long TRADE_PAID = 20L;
    private static final long PAY_PAID = 30L;
    private static final long TRADE_COMPLETED = 50L;
    private static final long FULFILL_WAIT_PICKUP = 60L;
    private static final long FULFILL_PICKED = 70L;
    private static final long DELIVERY_ARRIVED = 20L;
    private static final long DELIVERY_COMPLETED = 30L;
    private static final long SUBJECT_STATION = 4L;
    private static final long SUBJECT_LEADER = 5L;
    private static final long SUBJECT_USER = 6L;
    private static final long STATUS_LINE_TRADE = 1L;
    private static final long STATUS_LINE_FULFILL = 3L;
    private final OrdOrderMapper orderMapper;
    private final OrdOrderItemMapper orderItemMapper;
    private final OrdPickupConfirmRecordMapper pickupRecordMapper;
    private final OrdOrderStatusLogMapper statusLogMapper;
    private final DeliveryStationSnapshotGateway deliveryStationGateway;
    private final OutboxPublisher outboxPublisher;

    public OrderDeliveryConfirmationServiceImpl(final OrdOrderMapper orderMapper,
            final OrdOrderItemMapper orderItemMapper, final OrdPickupConfirmRecordMapper pickupRecordMapper,
            final OrdOrderStatusLogMapper statusLogMapper, final DeliveryStationSnapshotGateway deliveryStationGateway,
            final OutboxPublisher outboxPublisher) {
        this.orderMapper = orderMapper; this.orderItemMapper = orderItemMapper; this.pickupRecordMapper = pickupRecordMapper;
        this.statusLogMapper = statusLogMapper; this.deliveryStationGateway = deliveryStationGateway; this.outboxPublisher = outboxPublisher;
    }

    @Override
    @Transactional
    public OrderDeliveryConfirmResultDTO confirmDelivered(final OrderDeliveryConfirmCommandVO command) {
        validate(command);
        final OrdOrder order = orderMapper.selectByIdForUpdate(command.getOrderId());
        if (order == null) throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单不存在");
        final OrdOrderItem item = orderItemMapper.selectByIdForUpdate(command.getOrderItemId());
        if (item == null || !Objects.equals(item.getOrderId(), order.getId())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "订单商品不存在");
        }
        final OrdPickupConfirmRecord replay = pickupRecordMapper.selectByOrderItemAndKeyForUpdate(item.getId(), command.getIdempotentKey());
        if (replay != null) return snapshot(replay);
        validateSubject(order, item, command);
        validateDeliveryStation(item, command);
        if (!Objects.equals(order.getTradeStatus(), TRADE_PAID) || !Objects.equals(order.getPayStatus(), PAY_PAID)
                || (!Objects.equals(order.getFulfillStatus(), FULFILL_WAIT_PICKUP) && !Objects.equals(order.getFulfillStatus(), FULFILL_PICKED))) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前订单不可确认交付");
        }
        if (!Objects.equals(item.getFulfillStatus(), FULFILL_WAIT_PICKUP)) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "当前订单商品不可确认交付");
        }
        final long remaining = safe(item.getQty()) - safe(item.getRefundedQty()) - safe(item.getPickedQty());
        if (command.getQty() > remaining) throw new BusinessException(CommonErrorCode.CONFLICT, "确认数量超过待提货数量");
        final LocalDateTime now = LocalDateTime.now();
        final long afterPicked = safe(item.getPickedQty()) + command.getQty();
        final long beforeItemStatus = item.getFulfillStatus();
        item.setPickedQty(afterPicked);
        if (afterPicked == safe(item.getQty()) - safe(item.getRefundedQty())) item.setFulfillStatus(FULFILL_PICKED);
        item.setUpdateTime(now);
        orderItemMapper.updateById(item);
        if (!Objects.equals(beforeItemStatus, item.getFulfillStatus())) insertLog(order.getId(), item.getId(), STATUS_LINE_FULFILL,
                beforeItemStatus, item.getFulfillStatus(), command, now, "订单商品确认交付");

        final List<OrdOrderItem> allItems = orderItemMapper.selectByOrderIdForUpdate(order.getId());
        // A fully refunded line has no pickup operation, but it is complete from
        // the order's fulfillment perspective. Completion therefore uses the
        // durable quantities rather than only the display status field.
        boolean completed = !allItems.isEmpty() && allItems.stream().allMatch(row ->
                safe(row.getPickedQty()) + safe(row.getRefundedQty()) >= safe(row.getQty()));
        if (completed && !Objects.equals(order.getTradeStatus(), TRADE_COMPLETED)) {
            final long beforeTrade = order.getTradeStatus(); final long beforeFulfill = order.getFulfillStatus();
            order.setTradeStatus(TRADE_COMPLETED); order.setFulfillStatus(FULFILL_PICKED); order.setCompleteTime(now); order.setUpdateTime(now);
            orderMapper.updateById(order);
            insertLog(order.getId(), null, STATUS_LINE_TRADE, beforeTrade, TRADE_COMPLETED, command, now, "订单全部交付完成");
            insertLog(order.getId(), null, STATUS_LINE_FULFILL, beforeFulfill, FULFILL_PICKED, command, now, "订单全部交付完成");
            outboxPublisher.enqueue(new EventEnvelope("ORDER_COMPLETED-" + order.getId(), command.getIdempotentKey(),
                    String.valueOf(order.getId()), "ORDER_COMPLETED", 1, now, Map.of("orderId", order.getId())));
        }
        final OrdPickupConfirmRecord record = new OrdPickupConfirmRecord();
        record.setId(IdWorker.getId()); record.setOrderId(order.getId()); record.setOrderItemId(item.getId());
        record.setDeliveryStationId(command.getDeliveryStationId()); record.setPickedQty(command.getQty()); record.setAfterPickedQty(afterPicked);
        record.setAfterItemFulfillStatus(item.getFulfillStatus()); record.setAfterOrderTradeStatus(order.getTradeStatus());
        record.setAfterOrderFulfillStatus(order.getFulfillStatus()); record.setSourceType(command.getSourceType());
        record.setOperatorId(command.getOperatorContext().getOperatorId()); record.setOperatorType(command.getOperatorContext().getOperatorType());
        record.setPickupRequestKey(command.getIdempotentKey()); record.setCreateTime(now); record.setUpdateTime(now); record.setDeleted(0L);
        record.setResponseSnapshot("{\"orderId\":" + order.getId() + ",\"orderItemId\":" + item.getId()
                + ",\"acceptedQty\":" + command.getQty() + ",\"pickedQty\":" + afterPicked
                + ",\"orderItemFulfillStatus\":" + item.getFulfillStatus() + ",\"orderTradeStatus\":"
                + order.getTradeStatus() + ",\"orderFulfillStatus\":" + order.getFulfillStatus() + "}");
        pickupRecordMapper.insert(record);
        outboxPublisher.enqueue(OperationAuditEventFactory.success(
                "trade:order:delivery-confirm", "ORDER_ITEM_DELIVERY",
                order.getId() + ":" + item.getId(), String.valueOf(beforeItemStatus),
                String.valueOf(item.getFulfillStatus()), command.getIdempotentKey(), "订单商品确认交付"));
        return snapshot(record);
    }

    private void validate(final OrderDeliveryConfirmCommandVO command) {
        if (command == null || command.getOrderId() == null || command.getOrderItemId() == null || command.getDeliveryStationId() == null
                || command.getQty() == null || command.getQty() <= 0 || !StringUtils.hasText(command.getIdempotentKey()) || command.getOperatorContext() == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "订单、商品、配送批次、数量、幂等键和可信操作主体不能为空");
        }
        if (!Objects.equals(command.getSourceType(), OrderDeliveryConfirmCommandVO.SOURCE_USER)
                && !Objects.equals(command.getSourceType(), OrderDeliveryConfirmCommandVO.SOURCE_STATION)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "不支持的交付确认来源");
        }
    }

    private void validateSubject(final OrdOrder order, final OrdOrderItem item, final OrderDeliveryConfirmCommandVO command) {
        final OrderDeliveryConfirmCommandVO.OperatorContext context = command.getOperatorContext();
        if (Objects.equals(command.getSourceType(), OrderDeliveryConfirmCommandVO.SOURCE_USER)) {
            if (!Objects.equals(context.getSubjectType(), SUBJECT_USER)) {
                throw new BusinessException(CommonErrorCode.FORBIDDEN, "交付确认来源与认证主体不匹配");
            }
            if (!Objects.equals(order.getUserId(), context.getSubjectId())) throw new BusinessException(CommonErrorCode.FORBIDDEN, "不能确认其他用户订单");
            return;
        }
        if (!Objects.equals(context.getSubjectType(), SUBJECT_STATION)
                && !Objects.equals(context.getSubjectType(), SUBJECT_LEADER)) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "交付确认来源与认证主体不匹配");
        }
        if (!context.isAllPlatform() && (item.getStationId() == null || !context.getStationIds().contains(item.getStationId()))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "当前账号无权操作该自提点订单");
        }
    }

    private void validateDeliveryStation(final OrdOrderItem item, final OrderDeliveryConfirmCommandVO command) {
        if (!Objects.equals(item.getDeliveryStationId(), command.getDeliveryStationId())) throw new BusinessException(CommonErrorCode.CONFLICT, "配送自提点不属于订单商品对应配送批次");
        final DeliveryStationDTO station = deliveryStationGateway.getDeliveryStation(command.getDeliveryStationId());
        if (station == null || !Objects.equals(station.getId(), command.getDeliveryStationId()) || !Objects.equals(station.getStationId(), item.getStationId())
                || (!Objects.equals(station.getStatus(), DELIVERY_ARRIVED) && !Objects.equals(station.getStatus(), DELIVERY_COMPLETED))) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "配送尚未到达订单商品对应自提点");
        }
    }

    private void insertLog(final Long orderId, final Long itemId, final Long line, final Long before, final Long after,
            final OrderDeliveryConfirmCommandVO command, final LocalDateTime now, final String reason) {
        final OrdOrderStatusLog log = new OrdOrderStatusLog(); log.setId(IdWorker.getId()); log.setOrderId(orderId); log.setOrderItemId(itemId);
        log.setStatusLine(line); log.setBeforeStatus(before); log.setAfterStatus(after); log.setChangeReason(reason);
        log.setOperatorType(command.getOperatorContext().getOperatorType()); log.setOperatorId(command.getOperatorContext().getOperatorId());
        log.setCreateTime(now); log.setUpdateTime(now); log.setDeleted(0L); statusLogMapper.insert(log);
    }

    private OrderDeliveryConfirmResultDTO snapshot(final OrdPickupConfirmRecord record) {
        final OrderDeliveryConfirmResultDTO result = new OrderDeliveryConfirmResultDTO(); result.setOrderId(record.getOrderId()); result.setOrderItemId(record.getOrderItemId());
        result.setAcceptedQty(record.getPickedQty()); result.setPickedQty(record.getAfterPickedQty()); result.setOrderItemFulfillStatus(record.getAfterItemFulfillStatus());
        result.setOrderTradeStatus(record.getAfterOrderTradeStatus()); result.setOrderFulfillStatus(record.getAfterOrderFulfillStatus()); result.setOrderCompleted(Objects.equals(record.getAfterOrderTradeStatus(), TRADE_COMPLETED)); return result;
    }
    private long safe(final Long value) { return value == null ? 0L : value; }
}
