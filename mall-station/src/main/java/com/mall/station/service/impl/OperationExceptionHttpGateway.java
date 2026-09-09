package com.mall.station.service.impl;

import com.mall.api.operation.command.OperationExceptionCommand;
import com.mall.api.operation.dto.ExceptionRecordDTO;
import com.mall.api.station.vo.StationExceptionSubmitVO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentIdentityInternalServiceHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OperationExceptionHttpGateway implements OperationExceptionCommand {
    private static final String PATH = "/api/operation/exceptions/station-reports";
    private final RestClient client;
    private final String relaySecret;
    private final String commandSecret;

    public OperationExceptionHttpGateway(final RestClient.Builder builder,
            @Value("${mall.operation.base-url:http://mall-operation-support:18090}") final String baseUrl,
            @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}") final String relaySecret,
            @Value("${mall.internal-auth.caller-secrets.mall-station:}") final String commandSecret) {
        this.client = builder.baseUrl(baseUrl).build();
        this.relaySecret = relaySecret;
        this.commandSecret = commandSecret;
    }

    @Override
    public ExceptionRecordDTO reportStationException(final StationExceptionSubmitVO command) {
        final Result<ExceptionRecordDTO> result = client.post().uri(PATH)
                .headers(headers -> CurrentIdentityInternalServiceHeaders.apply(
                        headers, "POST", PATH, command, relaySecret, "mall-station",
                        "operation.exception.report", commandSecret, "station:exception:report"))
                .body(command).retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "Operation 异常命令无响应" : result.getMessage());
        }
        return result.getData();
    }
}
