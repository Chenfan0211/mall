package com.mall.operation.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import java.math.BigDecimal;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class TradeAfterSaleCommandHandler implements CoreEventHandler {

    public static final String RESERVATION_CONFIRM = "ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM";
    public static final String RESERVATION_RELEASE = "ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE";
    public static final String REFUND_SUCCESS = "REFUND_SUCCESS";

    private static final Set<String> SUPPORTED_EVENTS = Set.of(
            RESERVATION_CONFIRM, RESERVATION_RELEASE, REFUND_SUCCESS);

    private final TradeAfterSaleCommandGateway gateway;
    private final AfterSaleReservationReceiptGateway receiptGateway;
    private final ObjectMapper objectMapper;

    public TradeAfterSaleCommandHandler(final TradeAfterSaleCommandGateway gateway,
            final AfterSaleReservationReceiptGateway receiptGateway,
            final ObjectMapper objectMapper) {
        this.gateway = gateway;
        this.receiptGateway = receiptGateway;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(final String eventType) {
        return SUPPORTED_EVENTS.contains(eventType);
    }

    @Override
    public void handle(final EventEnvelope event) {
        if (event == null || !supports(event.getEventType())) {
            throw new IllegalArgumentException("不支持的 Trade 售后命令事件");
        }
        final CommandPayload payload = objectMapper.convertValue(event.getPayload(), CommandPayload.class);
        requirePositive(payload.afterSaleId, "售后单ID");
        requirePositive(payload.orderItemId, "订单商品ID");
        switch (event.getEventType()) {
            case RESERVATION_CONFIRM -> {
                requirePositive(payload.qty, "售后数量");
                confirmReservation(payload);
            }
            case RESERVATION_RELEASE -> gateway.release(payload.afterSaleId, payload.orderItemId);
            case REFUND_SUCCESS -> {
                requirePositive(payload.refundQty, "退款数量");
                if (!StringUtils.hasText(payload.refundNo)) {
                    throw new IllegalArgumentException("退款单号不能为空");
                }
                if (payload.refundAmount == null || payload.refundAmount.signum() <= 0) {
                    throw new IllegalArgumentException("退款金额必须大于0");
                }
                gateway.recordRefundSuccess(payload.afterSaleId, payload.orderItemId,
                        payload.refundQty, payload.refundNo);
            }
            default -> throw new IllegalArgumentException("不支持的 Trade 售后命令事件");
        }
    }

    private void confirmReservation(final CommandPayload payload) {
        try {
            gateway.confirm(payload.afterSaleId, payload.orderItemId, payload.qty);
        } catch (final RuntimeException ex) {
            try {
                receiptGateway.recordFailed(payload.afterSaleId, payload.orderItemId, ex.getMessage());
            } catch (final RuntimeException receiptFailure) {
                ex.addSuppressed(receiptFailure);
            }
            throw ex;
        }
        receiptGateway.recordConfirmed(payload.afterSaleId, payload.orderItemId);
    }

    private void requirePositive(final Long value, final String field) {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException(field + "必须大于0");
        }
    }

    public static final class CommandPayload {
        private Long afterSaleId;
        private Long orderItemId;
        private Long qty;
        private Long refundQty;
        private String refundNo;
        private BigDecimal refundAmount;

        public Long getAfterSaleId() { return afterSaleId; }
        public void setAfterSaleId(final Long value) { this.afterSaleId = value; }
        public Long getOrderItemId() { return orderItemId; }
        public void setOrderItemId(final Long value) { this.orderItemId = value; }
        public Long getQty() { return qty; }
        public void setQty(final Long value) { this.qty = value; }
        public Long getRefundQty() { return refundQty; }
        public void setRefundQty(final Long value) { this.refundQty = value; }
        public String getRefundNo() { return refundNo; }
        public void setRefundNo(final String value) { this.refundNo = value; }
        public BigDecimal getRefundAmount() { return refundAmount; }
        public void setRefundAmount(final BigDecimal value) { this.refundAmount = value; }
    }
}
