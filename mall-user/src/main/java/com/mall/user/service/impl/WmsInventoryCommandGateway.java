package com.mall.user.service.impl;

import com.mall.api.wms.dto.InventoryLockResult;
import com.mall.api.wms.vo.InventoryLockCommandVO;
import com.mall.api.wms.vo.InventoryLockRequestVO;
import com.mall.api.wms.vo.WmsCommandVO;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.security.InternalServiceRequestHeaders;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.service.InventoryCommandGateway;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClientException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 交易服务到 WMS 的内部命令适配器。网关转发的主体和权限通过标准请求头传递。 */
@Component
public class WmsInventoryCommandGateway implements InventoryCommandGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public WmsInventoryCommandGateway(final RestClient.Builder restClientBuilder,
            @Value("${mall.wms.base-url:http://mall-wms:18090}") final String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public InventoryLockResult lock(final String bizNo, final List<InventoryLockCommandVO> items,
            final Long accountId) {
        final InventoryLockRequestVO request = new InventoryLockRequestVO();
        request.setBizNo(bizNo);
        request.setItems(items);
        try {
            final com.mall.common.result.Result<InventoryLockResult> response = restClient.post()
                    .uri("/api/wms/inventory/locks")
                .headers(headers -> {
                    internalHeaders(headers, accountId, "wms:inventory-lock:create");
                    InternalServiceRequestHeaders.apply(headers, "mall-user", "wms.inventory.lock",
                            "POST", "/api/wms/inventory/locks", request,
                            commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", "/api/wms/inventory/locks",
                            request, relaySecret);
                })
                    .body(request).retrieve()
                    .body(new ParameterizedTypeReference<com.mall.common.result.Result<InventoryLockResult>>() { });
            if (response == null || !CommonErrorCode.SUCCESS.getCode().equals(response.getCode())
                    || response.getData() == null || !response.getData().isSuccess()
                    || !bizNo.equals(response.getData().getBizNo())) {
                final String message = response == null ? "库存服务无响应"
                        : (response.getMessage() == null ? "库存锁定失败" : response.getMessage());
                throw new BusinessException(CommonErrorCode.CONFLICT, message);
            }
            return response.getData();
        } catch (RestClientException exception) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "库存服务暂时不可用，请稍后重试");
        }
    }

    @Override
    public void release(final String bizNo, final Long accountId, final String idempotentKey) {
        command("/api/wms/inventory/locks/" + bizNo + "/release", accountId, idempotentKey,
                "wms:inventory-lock:release");
    }

    @Override
    public void confirmSold(final String bizNo, final Long accountId, final String idempotentKey) {
        command("/api/wms/inventory/locks/" + bizNo + "/confirm-sold", accountId, idempotentKey,
                "wms:inventory-lock:confirm-sold");
    }

    private void command(final String uri, final Long accountId, final String idempotentKey,
            final String authority) {
        final WmsCommandVO command = new WmsCommandVO();
        command.setIdempotentKey(idempotentKey);
        final com.mall.common.result.Result<Boolean> response = restClient.post().uri(uri)
                .headers(headers -> {
                    internalHeaders(headers, accountId, authority);
                    InternalServiceRequestHeaders.apply(headers, "mall-user",
                            "wms.inventory." + (authority.endsWith("release") ? "release" : "confirm-sold"),
                            "POST", uri, command, commandSecret());
                    InternalRelayHeaders.apply(headers, "POST", uri,
                            command, relaySecret);
                })
                .body(command).retrieve()
                .body(new ParameterizedTypeReference<com.mall.common.result.Result<Boolean>>() { });
        if (response == null || !CommonErrorCode.SUCCESS.getCode().equals(response.getCode())
                || !Boolean.TRUE.equals(response.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    response == null ? "库存命令无响应" : response.getMessage());
        }
    }

    private void internalHeaders(final HttpHeaders headers, final Long accountId, final String authority) {
        headers.set(AuthHeaderNames.ACCOUNT_ID, String.valueOf(accountId));
        headers.set(AuthHeaderNames.USERNAME, "mall-user-app");
        headers.set(AuthHeaderNames.AUTHORITIES, authority);
    }

    @Value("${mall.internal-auth.caller-secrets.mall-user:${MALL_INTERNAL_AUTH_MALL_USER:}}")
    private String commandSecret;

    private String commandSecret() {
        return commandSecret;
    }
}
