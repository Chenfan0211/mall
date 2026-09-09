package com.mall.trade.service.impl;

import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.trade.service.InventorySaleGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WmsInventorySaleGateway implements InventorySaleGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public WmsInventorySaleGateway(final RestClient.Builder restClientBuilder,
            @Value("${mall.wms.base-url:http://mall-wms:18090}") final String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public void confirmSold(final String orderNo, final Long accountId, final String idempotentKey) {
        command(orderNo, accountId, idempotentKey, "confirm-sold", "wms:inventory-lock:confirm-sold");
    }

    @Override
    public void release(final String orderNo, final Long accountId, final String idempotentKey) {
        command(orderNo, accountId, idempotentKey, "release", "wms:inventory-lock:release");
    }

    private void command(final String orderNo, final Long accountId, final String idempotentKey,
            final String action, final String authority) {
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(idempotentKey);
        final long trustedAccountId = accountId == null ? 0L : accountId;
        final String path = "/api/wms/inventory/locks/" + orderNo + "/" + action;
        final Result<Boolean> result = restClient.post().uri(path)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, String.valueOf(trustedAccountId));
                    headers.set(AuthHeaderNames.USERNAME, "mall-trade");
                    headers.set(AuthHeaderNames.AUTHORITIES, authority);
                    InternalServiceRequestHeaders.apply(headers, "mall-trade",
                            "wms.inventory." + ("confirm-sold".equals(action) ? "confirm-sold" : "release"),
                            "POST", path, command, commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", path, command, relaySecret);
                })
                .body(command).retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "库存补偿命令无响应" : result.getMessage());
        }
    }

    @Value("${mall.internal-auth.caller-secrets.mall-trade:${MALL_INTERNAL_AUTH_MALL_TRADE:}}")
    private String commandSecret;

    private String commandSecret() {
        return commandSecret;
    }
}
