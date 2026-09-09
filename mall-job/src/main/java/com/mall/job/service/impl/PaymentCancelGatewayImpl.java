package com.mall.job.service.impl;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.job.service.PaymentCancelGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the payment domain command instead of writing pay_trade from mall-job. */
@Component
public class PaymentCancelGatewayImpl implements PaymentCancelGateway {

    private final RestClient restClient;

    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public PaymentCancelGatewayImpl(final RestClient.Builder restClientBuilder,
            @Value("${mall.payment.base-url:http://mall-payment:18086}") final String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public void cancel(final String payNo, final String idempotentKey) {
        final String path = "/api/payment/trades/" + payNo + "/internal/cancel";
        final Map<String, String> command = Map.of("idempotentKey", idempotentKey);
        final Result<?> result = restClient.post().uri(path)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, "mall-job");
                    headers.set(AuthHeaderNames.AUTHORITIES, "payment:trade:cancel-internal");
                    InternalServiceRequestHeaders.apply(headers, "mall-job", "payment.trade.cancel",
                            "POST", path, command, commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", path, command, relaySecret);
                })
                .body(command)
                .retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "支付单取消无响应" : result.getMessage());
        }
    }

    @Value("${mall.internal-auth.caller-secrets.mall-job:${MALL_INTERNAL_AUTH_MALL_JOB:}}")
    private String commandSecret;

    private String commandSecret() { return commandSecret; }
}
