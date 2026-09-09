package com.mall.user.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.api.trade.vo.OrderItemAfterSaleCommandVO;
import com.mall.api.trade.InternalTradeCommandPurpose;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.AuthHeaderNames;
import com.mall.user.service.OrderItemAfterSaleGateway;
import java.time.Clock;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TradeOrderItemAfterSaleGateway implements OrderItemAfterSaleGateway {

    private static final String SERVICE_NAME = "mall-user";

    private final RestClient restClient;
    private final InternalServiceRequestSigner signer;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Supplier<String> nonceSupplier;
    private final String relaySecret;

    @Autowired
    public TradeOrderItemAfterSaleGateway(final RestClient.Builder builder,
            @Value("${mall.trade.base-url:http://mall-trade:18085}") final String baseUrl,
            @Value("${mall.internal-auth.signing-secret:}") final String secret,
            @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}") final String relaySecret,
            final ObjectMapper objectMapper) {
        this(builder, baseUrl, secret, relaySecret, objectMapper, Clock.systemUTC(), () -> UUID.randomUUID().toString());
    }

    TradeOrderItemAfterSaleGateway(final RestClient.Builder builder, final String baseUrl, final String secret,
            final ObjectMapper objectMapper, final Clock clock, final Supplier<String> nonceSupplier) {
        this(builder, baseUrl, secret, secret, objectMapper, clock, nonceSupplier);
    }

    TradeOrderItemAfterSaleGateway(final RestClient.Builder builder, final String baseUrl, final String secret,
            final String relaySecret, final ObjectMapper objectMapper, final Clock clock,
            final Supplier<String> nonceSupplier) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.signer = new InternalServiceRequestSigner(secret);
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.nonceSupplier = nonceSupplier;
        this.relaySecret = relaySecret;
    }

    @Override
    public void reserve(final Long afterSaleId, final Long orderItemId, final Long qty) {
        final String path = "/api/trade/order-items/" + orderItemId + "/aftersale-reservations";
        command(afterSaleId, qty, path);
    }

    private void command(final Long afterSaleId, final Long qty, final String path) {
        final OrderItemAfterSaleCommandVO request = new OrderItemAfterSaleCommandVO();
        request.setAfterSaleId(afterSaleId);
        request.setQty(qty);
        final long timestamp = clock.millis();
        final String nonce = nonceSupplier.get();
        final String purpose = InternalTradeCommandPurpose.RESERVE;
        final String body = serialize(request);
        final String bodySha256 = signer.sha256(body.getBytes(StandardCharsets.UTF_8));
        final String signature = signer.sign(
                SERVICE_NAME, purpose, HttpMethod.POST.name(), path, timestamp, nonce, bodySha256);
        final Result<Boolean> result = restClient.post().uri(path)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, SERVICE_NAME);
                    headers.set(AuthHeaderNames.AUTHORITIES, "trade:order-item:aftersale-reserve");
                    headers.set(InternalServiceAuthHeaders.SERVICE, SERVICE_NAME);
                    headers.set(InternalServiceAuthHeaders.PURPOSE, purpose);
                    headers.set(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(timestamp));
                    headers.set(InternalServiceAuthHeaders.NONCE, nonce);
                    headers.set(InternalServiceAuthHeaders.SIGNATURE, signature);
                    InternalRelayHeaders.apply(headers, HttpMethod.POST.name(), path, body, relaySecret);
                })
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(new ParameterizedTypeReference<>() { });
        requireSuccess(result);
    }


    private String serialize(final Object request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (final JsonProcessingException ex) {
            throw new IllegalStateException("内部售后数量命令序列化失败", ex);
        }
    }

    private void requireSuccess(final Result<Boolean> result) {
        if (result == null || !"0".equals(result.getCode()) || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "订单商品售后数量命令无响应" : result.getMessage());
        }
    }
}
