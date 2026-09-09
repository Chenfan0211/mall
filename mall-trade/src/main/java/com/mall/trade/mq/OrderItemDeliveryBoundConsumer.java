package com.mall.trade.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.EventConsumeRecordMapper;
import com.mall.common.event.EventConsumerCoordinator;
import com.mall.common.event.EventEnvelope;
import com.mall.common.event.EventRuntimeMetrics;
import com.mall.trade.service.OrderDeliveryBindingService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.MessageModel;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "true")
@RocketMQMessageListener(topic = "${mall.event.rocketmq.topic-prefix:MALL_}ORDER_ITEM_DELIVERY_BOUND",
        consumerGroup = "${mall.event.rocketmq.trade-consumer-group:mall_trade_group}_order_item_delivery_bound",
        consumeMode = ConsumeMode.CONCURRENTLY, messageModel = MessageModel.CLUSTERING)
public class OrderItemDeliveryBoundConsumer implements RocketMQListener<String> {
    private static final String EVENT_TYPE = "ORDER_ITEM_DELIVERY_BOUND";
    private final ObjectMapper objectMapper;
    private final EventConsumerCoordinator coordinator;

    public OrderItemDeliveryBoundConsumer(final ObjectMapper objectMapper,
            final OrderDeliveryBindingService service, final EventConsumeRecordMapper records,
            final ObjectProvider<EventRuntimeMetrics> metrics,
            @Value("${mall.event.rocketmq.trade-consumer-group:mall_trade_group}") final String group) {
        this.objectMapper = objectMapper;
        this.coordinator = new EventConsumerCoordinator(event -> service.bind(bindings(
                objectMapper.valueToTree(event.getPayload()))), records,
                group + "_order_item_delivery_bound", metrics.getIfAvailable(EventRuntimeMetrics::noop));
    }

    @Override
    public void onMessage(final String message) {
        try {
            final JsonNode root = objectMapper.readTree(message);
            if (!EVENT_TYPE.equals(root.path("eventType").asText())) return;
            final JsonNode payload = root.path("payload").isTextual()
                    ? objectMapper.readTree(root.path("payload").asText()) : root.path("payload");
            bindings(payload);
            final EventEnvelope event = new EventEnvelope(text(root, "msgId"),
                    root.path("traceId").asText(null), text(root, "bizKey"), EVENT_TYPE,
                    positiveInt(root, "eventVersion"), null, payload);
            final boolean consumed = coordinator.consume(event);
            final EventConsumerCoordinator.Status status = coordinator.statusOf(event);
            if (!consumed && (status == EventConsumerCoordinator.Status.RETRY
                    || status == EventConsumerCoordinator.Status.PROCESSING)) {
                throw new IllegalStateException("订单配送绑定待重试");
            }
        } catch (final IOException exception) {
            throw new IllegalArgumentException("订单配送绑定事件格式错误", exception);
        }
    }

    private static List<OrderDeliveryBindingService.Binding> bindings(final JsonNode payload) {
        final JsonNode source = payload.get("bindings");
        if (source == null || !source.isArray() || source.isEmpty()) {
            throw new IllegalArgumentException("订单配送绑定事件缺少 bindings");
        }
        final List<OrderDeliveryBindingService.Binding> result = new ArrayList<>();
        for (final JsonNode item : source) {
            result.add(new OrderDeliveryBindingService.Binding(positive(item, "orderId"),
                    positive(item, "orderItemId"), positive(item, "stationId"),
                    positive(item, "skuId"), positive(item, "deliveryStationId")));
        }
        return List.copyOf(result);
    }

    private static Long positive(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0L) {
            throw new IllegalArgumentException("订单配送绑定事件字段非法: " + field);
        }
        return value.longValue();
    }

    private static int positiveInt(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() <= 0) {
            throw new IllegalArgumentException("订单配送绑定事件字段非法: " + field);
        }
        return value.intValue();
    }

    private static String text(final JsonNode node, final String field) {
        final String value = node.path(field).asText(null);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("订单配送绑定事件缺少 " + field);
        return value;
    }
}
