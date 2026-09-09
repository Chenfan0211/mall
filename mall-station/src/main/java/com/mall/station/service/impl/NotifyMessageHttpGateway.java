package com.mall.station.service.impl;

import com.mall.api.notify.command.NotifyMessageCommand;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentIdentityRelayHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotifyMessageHttpGateway implements NotifyMessageCommand {
    private final RestClient client;
    private final String relaySecret;

    public NotifyMessageHttpGateway(final RestClient.Builder builder,
            @Value("${mall.notify.base-url:http://mall-operation-support:18090}") final String baseUrl,
            @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}") final String relaySecret) {
        this.client = builder.baseUrl(baseUrl).build();
        this.relaySecret = relaySecret;
    }

    @Override
    public boolean markRead(final Long messageId) {
        final String path = "/api/notify/messages/" + messageId + "/read";
        final Result<Boolean> result = client.post().uri(path)
                .headers(headers -> CurrentIdentityRelayHeaders.apply(
                        headers, "POST", path, "", relaySecret, "notify:message:read"))
                .retrieve().body(new ParameterizedTypeReference<>() { });
        if (result == null || !CommonErrorCode.SUCCESS.getCode().equals(result.getCode())
                || !Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(CommonErrorCode.CONFLICT,
                    result == null ? "Notify 消息命令无响应" : result.getMessage());
        }
        return true;
    }
}
