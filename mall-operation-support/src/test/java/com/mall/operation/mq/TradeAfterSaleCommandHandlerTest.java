package com.mall.operation.mq;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventEnvelope;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

class TradeAfterSaleCommandHandlerTest {

    private final TradeAfterSaleCommandGateway gateway = Mockito.mock(TradeAfterSaleCommandGateway.class);
    private final AfterSaleReservationReceiptGateway receiptGateway =
            Mockito.mock(AfterSaleReservationReceiptGateway.class);
    private final TradeAfterSaleCommandHandler handler =
            new TradeAfterSaleCommandHandler(gateway, receiptGateway, new ObjectMapper());

    @ParameterizedTest
    @ValueSource(strings = {
            "ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
            "ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE",
            "REFUND_SUCCESS"
    })
    void supports_tradeAfterSaleCommand_returnsTrue(final String eventType) {
        assertTrue(handler.supports(eventType));
    }

    @Test
    void supports_unrelatedEvent_returnsFalse() {
        assertFalse(handler.supports("ORDER_CREATED"));
    }

    @Test
    void handle_confirmReservation_recordsSuccessReceiptAfterTradeConfirmation() {
        handler.handle(event("ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
                Map.of("afterSaleId", 900101L, "orderItemId", 762001L, "qty", 2L)));

        verify(gateway).confirm(900101L, 762001L, 2L);
        verify(receiptGateway).recordConfirmed(900101L, 762001L);
    }

    @Test
    void handle_confirmReservation_tradeFailureRecordsFailureReceiptAndRemainsRetryable() {
        Mockito.doThrow(new IllegalStateException("数量已被其他售后占用"))
                .when(gateway).confirm(900101L, 762001L, 2L);

        assertThrows(IllegalStateException.class, () -> handler.handle(event(
                "ORDER_ITEM_AFTERSALE_RESERVATION_CONFIRM",
                Map.of("afterSaleId", 900101L, "orderItemId", 762001L, "qty", 2L))));

        verify(receiptGateway).recordFailed(900101L, 762001L, "数量已被其他售后占用");
    }

    @Test
    void handle_releaseReservation_callsTradeApiOnly() {
        handler.handle(event("ORDER_ITEM_AFTERSALE_RESERVATION_RELEASE",
                Map.of("afterSaleId", 900101L, "orderItemId", 762001L, "qty", 2L)));

        verify(gateway).release(900101L, 762001L);
    }

    @Test
    void handle_refundSuccess_callsTradeApiWithExactFingerprint() {
        handler.handle(event("REFUND_SUCCESS", Map.of(
                "afterSaleId", 900101L,
                "orderItemId", 762001L,
                "refundQty", 2L,
                "refundNo", "RF_ORDER_ITEM_1",
                "refundAmount", new BigDecimal("19.80"))));

        verify(gateway).recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1");
    }

    @Test
    void handle_missingRequiredPayload_rejectsBeforeRemoteCall() {
        final EventEnvelope event = event("REFUND_SUCCESS",
                Map.of("afterSaleId", 900101L, "orderItemId", 762001L));

        assertThrows(IllegalArgumentException.class, () -> handler.handle(event));
        verifyNoInteractions(gateway);
    }

    private EventEnvelope event(final String type, final Object payload) {
        return new EventEnvelope("msg-1", "trace-1", "900101:762001", type, 1,
                LocalDateTime.of(2026, 8, 30, 10, 0), payload);
    }
}
