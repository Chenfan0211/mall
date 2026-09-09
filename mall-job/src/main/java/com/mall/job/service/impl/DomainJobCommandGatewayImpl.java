package com.mall.job.service.impl;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.job.service.DomainJobCommandGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls the owning domain services. A missing or failed command is surfaced
 * as a retryable error instead of being hidden by a direct SQL fallback.
 */
@Component
public class DomainJobCommandGatewayImpl implements DomainJobCommandGateway {

    private final RestClient tradeClient;
    private final RestClient saleClient;
    private final RestClient financeClient;

    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public DomainJobCommandGatewayImpl(final RestClient.Builder builder,
            @Value("${mall.trade.base-url:http://mall-trade:18085}") final String tradeBaseUrl,
            @Value("${mall.sale.base-url:http://mall-sale:18084}") final String saleBaseUrl,
            @Value("${mall.finance.base-url:http://mall-finance:18089}") final String financeBaseUrl) {
        this.tradeClient = builder.baseUrl(tradeBaseUrl).build();
        this.saleClient = builder.baseUrl(saleBaseUrl).build();
        this.financeClient = builder.baseUrl(financeBaseUrl).build();
    }

    @Override
    public int closeTimeoutOrder(final String orderNo, final String idempotentKey) {
        return command(tradeClient, "/api/trade/orders/" + orderNo + "/internal/timeout-close", idempotentKey,
                "trade:order:timeout-close");
    }

    @Override
    public int retryInventoryRelease(final String orderNo, final String idempotentKey) {
        return command(tradeClient, "/api/trade/orders/" + orderNo + "/internal/inventory-release/retry",
                idempotentKey, "trade:order:inventory-release-retry");
    }

    @Override
    public int retryInventorySaleConfirmation(final String orderNo, final String idempotentKey) {
        return command(tradeClient, "/api/trade/orders/" + orderNo + "/internal/inventory-sale/retry",
                idempotentKey, "trade:order:inventory-sale-retry");
    }

    @Override
    public int closePeriod(final String periodNo, final String idempotentKey) {
        return command(saleClient, "/api/sale/periods/internal/close", idempotentKey,
                "sale:period:close-internal", Map.of("periodNo", periodNo));
    }

    @Override
    public int createReconciliationBatch(final String idempotentKey) {
        return command(financeClient, "/api/finance/settlements/reconciliations/internal/create", idempotentKey,
                "finance:reconciliation:create-internal");
    }

    private int command(final RestClient client, final String path, final String idempotentKey,
            final String authority) {
        return command(client, path, idempotentKey, authority, Map.of());
    }

    private int command(final RestClient client, final String path, final String idempotentKey,
            final String authority, final Map<String, String> extra) {
        final Map<String, String> body = new java.util.LinkedHashMap<>(extra);
        body.put("idempotentKey", idempotentKey);
        final Result<Object> result = client.post().uri(path)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, "mall-job");
                    headers.set(AuthHeaderNames.AUTHORITIES, authority);
                    InternalRelayHeaders.apply(headers, "POST", path, body, relaySecret);
                })
                .body(body)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode()) || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "领域任务命令无响应" : result.getMessage());
        }
        return 1;
    }
}
