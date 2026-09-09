package com.mall.payment.service.impl;

import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.payment.service.InventoryReleaseGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class WmsInventoryReleaseGateway implements InventoryReleaseGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public WmsInventoryReleaseGateway(final RestClient.Builder restClientBuilder,
            @Value("${mall.wms.base-url:http://mall-wms:18090}") final String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public void release(final String orderNo, final Long accountId, final String idempotentKey) {
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(idempotentKey);
        final long trustedAccountId = accountId == null ? 0L : accountId;
        final Result<Boolean> result = restClient.post().uri("/api/wms/inventory/locks/{bizNo}/release", orderNo)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, String.valueOf(trustedAccountId));
                    headers.set(AuthHeaderNames.USERNAME, "mall-settlement");
                    headers.set(AuthHeaderNames.AUTHORITIES, "wms:inventory-lock:release");
                    InternalServiceRequestHeaders.apply(headers, "mall-payment", "wms.inventory.release",
                            "POST", "/api/wms/inventory/locks/" + orderNo + "/release", command,
                            commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", "/api/wms/inventory/locks/" + orderNo + "/release",
                            command, relaySecret);
                })
                .body(command).retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "库存释放无响应" : result.getMessage());
        }
    }

    @Value("${mall.internal-auth.caller-secrets.mall-payment:${MALL_INTERNAL_AUTH_MALL_PAYMENT:}}")
    private String commandSecret;

    private String commandSecret() {
        return commandSecret;
    }
}
