package com.mall.wms.mq;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.wms.service.WmsInventoryEventCommandService.InventoryLockEventItem;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class InventoryEventPayload {
    private InventoryEventPayload() { }

    static JsonNode payload(final ObjectMapper objectMapper, final JsonNode root) throws IOException {
        final JsonNode payload = root.path("payload");
        return payload.isTextual() ? objectMapper.readTree(payload.asText()) : payload;
    }

    static String requiredText(final JsonNode node, final String field) {
        final String value = node.path(field).asText(null);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("库存事件字段缺失: " + field);
        }
        return value;
    }

    static List<InventoryLockEventItem> requiredItems(final JsonNode payload) {
        final JsonNode items = payload.get("items");
        if (items == null || !items.isArray() || items.isEmpty()) {
            throw new IllegalArgumentException("库存事件字段缺失或非法: items");
        }
        final List<InventoryLockEventItem> result = new ArrayList<>();
        final Set<String> periodSkus = new HashSet<>();
        for (final JsonNode item : items) {
            final long periodId = requiredPositiveLong(item, "periodId");
            final long skuId = requiredPositiveLong(item, "skuId");
            final long quantity = requiredPositiveLong(item, "quantity");
            if (!periodSkus.add(periodId + ":" + skuId)) {
                throw new IllegalArgumentException("库存事件不能重复包含相同团期 SKU");
            }
            result.add(new InventoryLockEventItem(periodId, skuId, quantity));
        }
        return List.copyOf(result);
    }

    private static long requiredPositiveLong(final JsonNode node, final String field) {
        final JsonNode value = node == null ? null : node.get(field);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()
                || value.longValue() <= 0L) {
            throw new IllegalArgumentException("库存事件字段缺失或非法: " + field);
        }
        return value.longValue();
    }
}
