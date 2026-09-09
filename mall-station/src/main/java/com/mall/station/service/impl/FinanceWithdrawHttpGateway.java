package com.mall.station.service.impl;

import com.mall.api.finance.command.FinanceWithdrawCommand;
import com.mall.api.finance.command.WithdrawApplyCommand;
import com.mall.api.finance.dto.WithdrawApplyDTO;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.common.result.Result;
import com.mall.common.security.CurrentIdentityRelayHeaders;
import com.mall.common.security.CurrentIdentityInternalServiceHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Signed, identity-preserving façade to the Finance-owned withdraw command. */
@Component
public class FinanceWithdrawHttpGateway implements FinanceWithdrawCommand {

    private static final String APPLY_PATH = "/api/finance/withdraws";
    private final RestClient restClient;

    @Value("${mall.security.internal-relay-secret:${MALL_INTERNAL_RELAY_SECRET:}}")
    private String relaySecret;
    @Value("${mall.internal-auth.caller-secrets.mall-station:}")
    private String commandSecret;

    public FinanceWithdrawHttpGateway(final RestClient.Builder builder,
            @Value("${mall.finance.base-url:http://mall-finance:18089}") final String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    @Override
    public WithdrawApplyDTO applyWithdraw(final WithdrawApplyCommand command) {
        final Result<WithdrawApplyDTO> result = restClient.post().uri(APPLY_PATH)
                .headers(headers -> internalHeaders(headers, "POST", APPLY_PATH, command, "finance.withdraw.apply"))
                .body(command)
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return requireData(result);
    }

    @Override
    public WithdrawApplyDTO cancelWithdraw(final Long withdrawApplyId) {
        if (withdrawApplyId == null) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "提现申请ID不能为空");
        }
        final String path = APPLY_PATH + "/" + withdrawApplyId + "/cancel";
        final Result<WithdrawApplyDTO> result = restClient.post().uri(path)
                .headers(headers -> internalHeaders(headers, "POST", path, "", "finance.withdraw.cancel"))
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return requireData(result);
    }

    private void internalHeaders(final HttpHeaders headers, final String method, final String path,
            final Object body, final String purpose) {
        CurrentIdentityInternalServiceHeaders.apply(headers, method, path, body, relaySecret,
                "mall-station", purpose, commandSecret, null);
    }

    private WithdrawApplyDTO requireData(final Result<WithdrawApplyDTO> result) {
        if (result == null || result.getData() == null) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "财务提现命令未返回有效结果");
        }
        return result.getData();
    }
}
