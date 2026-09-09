package com.mall.trade.service.impl;

import com.mall.api.wms.dto.DeliveryStationDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.trade.service.DeliveryStationSnapshotGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class WmsDeliveryStationSnapshotGateway implements DeliveryStationSnapshotGateway {
    private final RestClient restClient;
    public WmsDeliveryStationSnapshotGateway(final RestClient.Builder builder,
            @Value("${mall.wms.base-url:http://mall-wms:18090}") final String baseUrl) { restClient = builder.baseUrl(baseUrl).build(); }
    @Override public DeliveryStationDTO getDeliveryStation(final Long id) {
        try {
            final com.mall.common.result.Result<DeliveryStationDTO> response = restClient.get().uri("/api/wms/outbound/delivery-stations/{id}", id)
                    .retrieve().body(new ParameterizedTypeReference<com.mall.common.result.Result<DeliveryStationDTO>>() { });
            if (response == null || !CommonErrorCode.SUCCESS.getCode().equals(response.getCode())) {
                throw new BusinessException(CommonErrorCode.CONFLICT, response == null ? "配送服务无响应" : response.getMessage());
            }
            return response.getData();
        } catch (RestClientException exception) { throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "配送服务暂时不可用"); }
    }
}
