package com.mall.payment.service.impl;

import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.exception.BusinessException;
import com.mall.api.aftersale.dto.AfterSaleDTO;
import com.mall.common.result.Result;
import org.springframework.core.ParameterizedTypeReference;
import com.mall.payment.service.AfterSaleRefundGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 支付域回写售后退款结果的内部适配器。 */
@Component
public class AfterSaleRefundResultGateway implements AfterSaleRefundGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public AfterSaleRefundResultGateway(final RestClient.Builder builder,
            @Value("${mall.aftersale.base-url:http://mall-aftersale:18087}") final String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public void markRefundResult(final Long afterSaleId, final String refundNo, final boolean success,
            final String failReason) {
        final Map<String, Object> body = Map.of("refundNo", refundNo, "success", success,
                "failReason", failReason == null ? "" : failReason);
        final Result<AfterSaleDTO> result = restClient.post()
                .uri("/api/aftersale/after-sales/internal/after-sales/{id}/refund-result", afterSaleId)
                .headers(headers -> {
                    internalHeaders(headers, "aftersale:refund:callback");
                    InternalRelayHeaders.apply(headers, "POST", "/api/aftersale/after-sales/internal/after-sales/" + afterSaleId + "/refund-result",
                            body, relaySecret);
                })
                .body(body)
                .retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null || result.getMessage() == null ? "售后退款状态回写失败" : result.getMessage());
        }
    }

    private void internalHeaders(final HttpHeaders headers, final String authority) {
        headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
        headers.set(AuthHeaderNames.USERNAME, "mall-payment");
        headers.set(AuthHeaderNames.AUTHORITIES, authority);
    }
}
