package com.mall.payment.service.impl;

import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import org.springframework.core.ParameterizedTypeReference;
import com.mall.payment.service.OrderPaymentGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** settlement 到 trade 的内部 HTTP 命令适配器。 */
@Component
public class TradeOrderPaymentGateway implements OrderPaymentGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public TradeOrderPaymentGateway(final RestClient.Builder restClientBuilder,
            @Value("${mall.trade.base-url:http://mall-trade:18085}") final String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public void markPaid(final String orderNo, final String payNo, final String idempotentKey) {
        final Map<String, String> body = Map.of("payNo", payNo, "idempotentKey", idempotentKey);
        final Result<Boolean> result = restClient.post().uri("/api/trade/orders/{orderNo}/mark-paid", orderNo)
                .headers(headers -> {
                    internalHeaders(headers, "trade:order:mark-paid");
                    InternalServiceRequestHeaders.apply(headers, "mall-payment", "trade.order.mark-paid",
                            "POST", "/api/trade/orders/" + orderNo + "/mark-paid", body,
                            commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", "/api/trade/orders/" + orderNo + "/mark-paid",
                            body, relaySecret);
                })
                .body(body)
                .retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "订单支付状态回写无响应" : result.getMessage());
        }
    }

    private void internalHeaders(final HttpHeaders headers, final String authority) {
        headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
        headers.set(AuthHeaderNames.USERNAME, "mall-settlement");
        headers.set(AuthHeaderNames.AUTHORITIES, authority);
    }

    @Value("${mall.internal-auth.caller-secrets.mall-payment:${MALL_INTERNAL_AUTH_MALL_PAYMENT:}}")
    private String commandSecret;

    private String commandSecret() {
        return commandSecret;
    }
}
