package com.mall.operation.service.impl;

import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentIdentityRelayHeaders;
import com.mall.operation.service.TradeOrderItemSnapshotGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TradeOrderItemSnapshotHttpGateway implements TradeOrderItemSnapshotGateway {
    private final RestClient client;
    private final String relaySecret;

    public TradeOrderItemSnapshotHttpGateway(final RestClient.Builder builder,
            @Value("${mall.trade.base-url:http://mall-trade:18083}") final String baseUrl,
            @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}") final String relaySecret) {
        this.client = builder.baseUrl(baseUrl).build();
        this.relaySecret = relaySecret;
    }

    @Override
    public OrderItemDTO getOrderItem(final Long orderItemId) {
        final String path = "/api/trade/order-items/" + orderItemId;
        final Result<OrderItemDTO> result = client.get().uri(path)
                .headers(headers -> CurrentIdentityRelayHeaders.apply(
                        headers, "GET", path, "", relaySecret, "trade:order-item:view"))
                .retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "Trade 订单商品查询无响应" : result.getMessage());
        }
        return result.getData();
    }
}
