package com.mall.job.service.impl;

import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.job.service.InventoryLockGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the WMS domain command instead of writing WMS tables from mall-job. */
@Component
public class WmsInventoryLockGateway implements InventoryLockGateway {

    private final RestClient restClient;

    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public WmsInventoryLockGateway(final RestClient.Builder restClientBuilder,
            @Value("${mall.wms.base-url:http://mall-wms:18090}") final String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public void release(final String bizNo, final String idempotentKey) {
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(idempotentKey);
        final String path = "/api/wms/inventory/locks/" + bizNo + "/release";
        final Result<Boolean> result = restClient.post()
                .uri("/api/wms/inventory/locks/{bizNo}/release", bizNo)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, "mall-job");
                    headers.set(AuthHeaderNames.AUTHORITIES, "wms:inventory-lock:release");
                    InternalServiceRequestHeaders.apply(headers, "mall-job", "wms.inventory.release",
                            "POST", path, command, commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", path, command, relaySecret);
                })
                .body(command)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "WMS库存释放无响应" : result.getMessage());
        }
    }

    @Override
    public void releaseOrphans(final String idempotentKey) {
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(idempotentKey);
        final String path = "/api/wms/inventory/locks/orphans/release";
        final Result<Boolean> result = restClient.post().uri(path)
                .headers(headers -> {
                    headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
                    headers.set(AuthHeaderNames.USERNAME, "mall-job");
                    headers.set(AuthHeaderNames.AUTHORITIES, "wms:inventory-lock:release");
                    InternalServiceRequestHeaders.apply(headers, "mall-job", "wms.inventory.release",
                            "POST", path, command, commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", path, command, relaySecret);
                })
                .body(command)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "WMS孤儿库存锁释放无响应" : result.getMessage());
        }
    }

    @Value("${mall.internal-auth.caller-secrets.mall-job:${MALL_INTERNAL_AUTH_MALL_JOB:}}")
    private String commandSecret;

    private String commandSecret() {
        return commandSecret;
    }
}
