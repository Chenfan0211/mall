package com.mall.station.service.impl;
import com.mall.api.trade.dto.OrderDeliveryConfirmResultDTO;
import com.mall.api.trade.vo.OrderDeliveryConfirmCommandVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.security.CurrentIdentityInternalServiceHeaders;
import com.mall.station.service.TradeDeliveryConfirmationGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
@Component public class TradeDeliveryConfirmationGatewayImpl implements TradeDeliveryConfirmationGateway {
    private final RestClient client; @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}") private String relaySecret;
    @Value("${mall.internal-auth.caller-secrets.mall-station:}") private String commandSecret;
    public TradeDeliveryConfirmationGatewayImpl(RestClient.Builder builder, @Value("${mall.trade.base-url:http://mall-trade:18083}") String baseUrl) { client = builder.baseUrl(baseUrl).build(); }
    @Override public OrderDeliveryConfirmResultDTO confirm(OrderDeliveryConfirmCommandVO command, Long accountId) { final String path = "/api/trade/orders/delivery-confirm";
        try { final com.mall.common.result.Result<OrderDeliveryConfirmResultDTO> result = client.post().uri(path).headers(h -> headers(h, accountId, command, path)).body(command).retrieve().body(new ParameterizedTypeReference<com.mall.common.result.Result<OrderDeliveryConfirmResultDTO>>() { });
            if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode()) || result.getData() == null) throw new BusinessException(CommonErrorCode.CONFLICT, result == null ? "订单服务无响应" : result.getMessage()); return result.getData();
        } catch (RestClientException ex) { throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "订单服务暂时不可用"); } }
    private void headers(HttpHeaders h, Long accountId, OrderDeliveryConfirmCommandVO command, String path) {
        CurrentIdentityInternalServiceHeaders.apply(h, "POST", path, command, relaySecret,
                "mall-station", "trade.order.delivery-confirm", commandSecret,
                "trade:order:delivery-confirm");
    }
}
