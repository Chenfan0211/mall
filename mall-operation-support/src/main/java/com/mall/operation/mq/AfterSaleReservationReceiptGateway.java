package com.mall.operation.mq;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.api.aftersale.InternalAfterSaleCommandPurpose;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.api.aftersale.vo.AfterSaleReservationReceiptVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AfterSaleReservationReceiptGateway {

    private static final String SERVICE_NAME = "mall-operation-support";
    private static final int MAX_FAIL_REASON_LENGTH = 500;

    private final RestClient restClient;
    private final InternalServiceRequestSigner signer;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Supplier<String> nonceSupplier;
    private final String relaySecret;

    @Autowired
    public AfterSaleReservationReceiptGateway(final RestClient.Builder builder,
            @Value("${mall.aftersale.base-url:http://mall-settlement:18086}") final String baseUrl,
            @Value("${mall.internal-auth.signing-secret:}") final String secret,
            @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}") final String relaySecret,
            final ObjectMapper objectMapper) {
        this(builder, baseUrl, secret, relaySecret, objectMapper, Clock.systemUTC(), () -> UUID.randomUUID().toString());
    }

    AfterSaleReservationReceiptGateway(final RestClient.Builder builder, final String baseUrl,
            final String secret, final ObjectMapper objectMapper, final Clock clock,
            final Supplier<String> nonceSupplier) {
        this(builder, baseUrl, secret, secret, objectMapper, clock, nonceSupplier);
    }

    AfterSaleReservationReceiptGateway(final RestClient.Builder builder, final String baseUrl,
            final String secret, final String relaySecret, final ObjectMapper objectMapper, final Clock clock,
            final Supplier<String> nonceSupplier) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.signer = new InternalServiceRequestSigner(secret);
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.nonceSupplier = nonceSupplier;
        this.relaySecret = relaySecret;
    }

    public void recordConfirmed(final Long afterSaleId, final Long orderItemId) {
        command(afterSaleId, orderItemId, true, null,
                "reservation-confirmed:" + afterSaleId + ':' + orderItemId);
    }

    public void recordFailed(final Long afterSaleId, final Long orderItemId, final String failReason) {
        command(afterSaleId, orderItemId, false, normalizeFailReason(failReason),
                "reservation-failed:" + afterSaleId + ':' + orderItemId);
    }

    private void command(final Long afterSaleId, final Long orderItemId, final boolean confirmed,
            final String failReason, final String idempotentKey) {
        final AfterSaleReservationReceiptVO request = new AfterSaleReservationReceiptVO();
        request.setConfirmed(confirmed);
        request.setFailReason(failReason);
        request.setIdempotentKey(idempotentKey);
        request.setOrderItemId(orderItemId);
        final String path = "/api/aftersale/after-sales/" + afterSaleId + "/reservation-receipt";
        final String body = serialize(request);
        final long timestamp = clock.millis();
        final String nonce = nonceSupplier.get();
        final String bodySha256 = signer.sha256(body.getBytes(StandardCharsets.UTF_8));
        final String signature = signer.sign(SERVICE_NAME,
                InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT, HttpMethod.POST.name(), path,
                timestamp, nonce, bodySha256);
        final Result<AfterSaleDTO> result = restClient.post().uri(path)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, SERVICE_NAME);
                    headers.set(AuthHeaderNames.AUTHORITIES, "aftersale:reservation-receipt:record");
                    headers.set(InternalServiceAuthHeaders.SERVICE, SERVICE_NAME);
                    headers.set(InternalServiceAuthHeaders.PURPOSE,
                            InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT);
                    headers.set(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(timestamp));
                    headers.set(InternalServiceAuthHeaders.NONCE, nonce);
                    headers.set(InternalServiceAuthHeaders.SIGNATURE, signature);
                    InternalRelayHeaders.apply(headers, HttpMethod.POST.name(), path, body, relaySecret);
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || !"0".equals(result.getCode()) || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "售后数量占用回执无响应" : result.getMessage());
        }
    }


    private String serialize(final AfterSaleReservationReceiptVO request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (final JsonProcessingException ex) {
            throw new IllegalStateException("售后数量占用回执序列化失败", ex);
        }
    }

    private String normalizeFailReason(final String failReason) {
        final String value = failReason == null || failReason.isBlank() ? "Trade 数量占用确认失败" : failReason;
        return value.length() <= MAX_FAIL_REASON_LENGTH ? value : value.substring(0, MAX_FAIL_REASON_LENGTH);
    }
}
