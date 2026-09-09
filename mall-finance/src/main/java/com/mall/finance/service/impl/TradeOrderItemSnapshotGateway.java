package com.mall.finance.service.impl;

import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.finance.service.OrderItemSnapshotGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 通过订单域只读接口获取扣佣所需数量，不跨域直连数据库。 */
@Component
public class TradeOrderItemSnapshotGateway implements OrderItemSnapshotGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public TradeOrderItemSnapshotGateway(final RestClient.Builder builder,
            @Value("${mall.trade.base-url:http://mall-trade:18085}") final String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public Snapshot getOrderItem(final Long orderItemId) {
        final Result<OrderItemDTO> result = restClient.get().uri("/api/trade/order-items/{id}", orderItemId)
                .headers(headers -> {
                    internalHeaders(headers);
                    InternalRelayHeaders.apply(headers, "GET", "/api/trade/order-items/" + orderItemId,
                            "", relaySecret);
                })
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || result.getData() == null || result.getData().getQty() == null
                || result.getData().getQty() <= 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "订单商品数量不可用，佣金扣回可重试");
        }
        return new Snapshot(result.getData().getOrderId(), result.getData().getQty());
    }

    private void internalHeaders(final HttpHeaders headers) {
        headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
        headers.set(AuthHeaderNames.USERNAME, "mall-finance");
        headers.set(AuthHeaderNames.AUTHORITIES, "trade:order-item:view");
    }
}
