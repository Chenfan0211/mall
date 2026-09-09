package com.mall.job.service.impl;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.job.service.SplitRetryGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Signed Finance-domain split recovery command. */
@Component
public class SplitRetryGatewayImpl implements SplitRetryGateway {

    private static final String PATH = "/api/finance/commissions/splits/internal/recover";

    private final RestClient restClient;

    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public SplitRetryGatewayImpl(final RestClient.Builder builder,
            @Value("${mall.finance.base-url:http://mall-finance:18089}") final String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public int retryFailedSplits(final String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "分账恢复幂等键不能为空");
        }
        final Map<String, String> command = Map.of("idempotentKey", idempotentKey);
        final Result<Integer> result = restClient.post().uri(PATH)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, "mall-job");
                    headers.set(AuthHeaderNames.AUTHORITIES, "finance:split:recover-internal");
                    InternalRelayHeaders.apply(headers, "POST", PATH, command, relaySecret);
                })
                .body(command)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "分账恢复命令无响应" : result.getMessage());
        }
        return result.getData();
    }
}
