package com.mall.aftersale.service.impl;

import com.mall.aftersale.entity.AfsAfterSale;
import com.mall.aftersale.service.PaymentRefundGateway;
import com.mall.api.aftersale.vo.AfterSaleRefundVO;
import com.mall.api.payment.dto.RefundTradeDTO;
import com.mall.api.payment.vo.RefundCreateVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalRelayHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** 售后服务调用支付服务的内部适配器。 */
@Component
public class PaymentRefundCommandGateway implements PaymentRefundGateway {

    private final RestClient restClient;
    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;

    public PaymentRefundCommandGateway(final RestClient.Builder builder,
            @Value("${mall.payment.base-url:http://mall-payment:18086}") final String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public String createRefund(final AfsAfterSale afterSale, final AfterSaleRefundVO request) {
        final RefundCreateVO command = new RefundCreateVO();
        command.setOrderId(afterSale.getOrderId());
        command.setAfterSaleId(afterSale.getId());
        command.setOrderItemId(request.getOrderItemId());
        command.setRefundQty(request.getRefundQty());
        command.setRefundAmount(request.getRefundAmount());
        command.setIdempotentKey(request.getIdempotentKey());
        final Result<RefundTradeDTO> result = restClient.post().uri("/api/payment/refunds")
                .headers(headers -> {
                    internalHeaders(headers, "payment:refund:create");
                    InternalRelayHeaders.apply(headers, "POST", "/api/payment/refunds", command, relaySecret);
                })
                .body(command).retrieve().body(new ParameterizedTypeReference<>() { });
        return refundNo(result);
    }

    @Override
    public String retryRefund(final AfsAfterSale afterSale, final AfterSaleRefundVO request) {
        final Result<RefundTradeDTO> result = restClient.post()
                .uri("/api/payment/refunds/after-sales/{afterSaleId}/retry", afterSale.getId())
                .headers(headers -> {
                    internalHeaders(headers, "payment:refund:retry");
                    InternalRelayHeaders.apply(headers, "POST", "/api/payment/refunds/after-sales/" + afterSale.getId() + "/retry",
                            request, relaySecret);
                })
                .body(request).retrieve().body(new ParameterizedTypeReference<>() { });
        return refundNo(result);
    }

    private String refundNo(final Result<RefundTradeDTO> result) {
        if (result == null || result.getData() == null || !org.springframework.util.StringUtils.hasText(result.getData().getRefundNo())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "支付域未返回有效退款单号");
        }
        return result.getData().getRefundNo();
    }

    private void internalHeaders(final HttpHeaders headers, final String authority) {
        headers.set(AuthHeaderNames.ACCOUNT_ID, "0");
        headers.set(AuthHeaderNames.USERNAME, "mall-aftersale");
        headers.set(AuthHeaderNames.AUTHORITIES, authority);
    }
}
