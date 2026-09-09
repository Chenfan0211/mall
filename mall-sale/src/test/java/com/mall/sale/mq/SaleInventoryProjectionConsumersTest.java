package com.mall.sale.mq;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.sale.service.SaleInventoryProjectionService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SaleInventoryProjectionConsumersTest {

    @Test
    void duplicateLockedDeliveryUpdatesProjectionOnlyOnce() {
        final SaleInventoryProjectionService service = Mockito.mock(SaleInventoryProjectionService.class);
        final SaleInventoryProjectionConsumers.Locked consumer =
                new SaleInventoryProjectionConsumers.Locked(new ObjectMapper(), service);
        final String message = message("INVENTORY_LOCKED", "LOCK-ORDER-1",
                "[{\"periodId\":11,\"skuId\":21,\"quantity\":2}]");

        consumer.onMessage(message);
        consumer.onMessage(message);

        verify(service, times(1)).apply(eq("INVENTORY_LOCKED"), any());
    }

    @Test
    void releaseAndSoldPayloadsReachTheirOwnProjectionCommands() {
        final SaleInventoryProjectionService service = Mockito.mock(SaleInventoryProjectionService.class);
        final ObjectMapper objectMapper = new ObjectMapper();

        new SaleInventoryProjectionConsumers.Released(objectMapper, service).onMessage(
                message("INVENTORY_RELEASED", "RELEASE-ORDER-1",
                        "[{\"periodId\":11,\"skuId\":21,\"quantity\":2}]"));
        new SaleInventoryProjectionConsumers.Sold(objectMapper, service).onMessage(
                messageWithStringPayload("INVENTORY_SOLD", "SOLD-ORDER-1",
                        "[{\"periodId\":11,\"skuId\":21,\"quantity\":2}]"));

        verify(service).apply(eq("INVENTORY_RELEASED"), any());
        verify(service).apply(eq("INVENTORY_SOLD"), any());
    }

    @Test
    void malformedItemIsRejectedBeforeProjectionMutation() {
        final SaleInventoryProjectionService service = Mockito.mock(SaleInventoryProjectionService.class);
        final SaleInventoryProjectionConsumers.Locked consumer =
                new SaleInventoryProjectionConsumers.Locked(new ObjectMapper(), service);

        assertThrows(IllegalArgumentException.class, () -> consumer.onMessage(
                message("INVENTORY_LOCKED", "LOCK-ORDER-1",
                        "[{\"periodId\":11,\"skuId\":21,\"quantity\":0}]")));

        verify(service, never()).apply(any(), any());
    }

    private static String message(final String type, final String bizKey, final String items) {
        return "{\"msgId\":\"msg-" + bizKey + "\",\"traceId\":\"trace-1\","
                + "\"bizKey\":\"" + bizKey + "\",\"eventType\":\"" + type + "\","
                + "\"eventVersion\":1,\"payload\":{\"orderNo\":\"ORDER-1\",\"items\":" + items + "}}";
    }

    private static String messageWithStringPayload(final String type, final String bizKey, final String items) {
        try {
            final ObjectMapper mapper = new ObjectMapper();
            final String payload = "{\"orderNo\":\"ORDER-1\",\"items\":" + items + "}";
            return mapper.writeValueAsString(Map.of(
                    "msgId", "msg-" + bizKey,
                    "traceId", "trace-1",
                    "bizKey", bizKey,
                    "eventType", type,
                    "eventVersion", 1,
                    "payload", payload));
        } catch (final Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
