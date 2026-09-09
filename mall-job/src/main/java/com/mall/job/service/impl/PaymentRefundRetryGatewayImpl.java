package com.mall.job.service.impl;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.job.service.PaymentRefundRetryGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Signed Payment-domain recovery command; no payment table is written by mall-job. */
@Component
public class PaymentRefundRetryGatewayImpl implements PaymentRefundRetryGateway {

    private static final String PATH = "/api/payment/refunds/internal/recover";

    private final RestClient restClient;

    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public PaymentRefundRetryGatewayImpl(final RestClient.Builder builder,
            @Value("${mall.payment.base-url:http://mall-payment:18086}") final String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public int retryFailedRefunds(final String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "退款恢复幂等键不能为空");
        }
        final Map<String, String> command = Map.of("idempotentKey", idempotentKey);
        final Result<Integer> result = restClient.post().uri(PATH)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, "mall-job");
                    headers.set(AuthHeaderNames.AUTHORITIES, "payment:refund:recover-internal");
                    InternalServiceRequestHeaders.apply(headers, "mall-job", "payment.refund.recover",
                            "POST", PATH, command, commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", PATH, command, relaySecret);
                })
                .body(command)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "退款恢复命令无响应" : result.getMessage());
        }
        return result.getData();
    }

    @Value("${mall.internal-auth.caller-secrets.mall-job:${MALL_INTERNAL_AUTH_MALL_JOB:}}")
    private String commandSecret;

    private String commandSecret() { return commandSecret; }
}
