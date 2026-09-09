package com.mall.user.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.mall.api.trade.InternalTradeCommandPurpose;
import com.mall.common.exception.BusinessException;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceRequestSigner;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TradeOrderItemAfterSaleGatewayTest {

    private static final String SECRET = "round5-test-internal-secret-32-bytes";
    private static final long TIMESTAMP = 1788062400000L;
    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochMilli(TIMESTAMP), ZoneOffset.UTC);

    @Test
    void reserve_sendsHmacIdentityWithoutForgeableGatewayHeaders() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final TradeOrderItemAfterSaleGateway gateway = gateway(builder, "nonce-reserve");
        final String path = "/api/trade/order-items/762001/aftersale-reservations";
        final String body = "{\"afterSaleId\":900101,\"qty\":2}";
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(SECRET);
        final String signature = signer.sign("mall-user", InternalTradeCommandPurpose.RESERVE,
                HttpMethod.POST.name(), path, TIMESTAMP, "nonce-reserve",
                signer.sha256(body.getBytes(StandardCharsets.UTF_8)));
        server.expect(once(), requestTo("http://mall-trade:18085" + path))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(InternalServiceAuthHeaders.SERVICE, "mall-user"))
                .andExpect(header(InternalServiceAuthHeaders.PURPOSE, InternalTradeCommandPurpose.RESERVE))
                .andExpect(header(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(TIMESTAMP)))
                .andExpect(header(InternalServiceAuthHeaders.NONCE, "nonce-reserve"))
                .andExpect(header(InternalServiceAuthHeaders.SIGNATURE, signature))
                .andExpect(header(AuthHeaderNames.ACCOUNT_ID, "0"))
                .andExpect(header(AuthHeaderNames.USERNAME, "mall-user"))
                .andExpect(header(AuthHeaderNames.AUTHORITIES, "trade:order-item:aftersale-reserve"))
                .andExpect(header(AuthHeaderNames.RELAY_SERVICE, "mall-gateway"))
                .andExpect(header(AuthHeaderNames.RELAY_SIGNATURE,
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())))
                .andRespond(withSuccess("{\"code\":\"0\",\"data\":true}", MediaType.APPLICATION_JSON));

        gateway.reserve(900101L, 762001L, 2L);
        server.verify();
    }

    @Test
    void reserve_rejectsTradeBusinessFailure() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final TradeOrderItemAfterSaleGateway gateway = gateway(builder, "nonce-failure");
        server.expect(once(), requestTo("http://mall-trade:18085/api/trade/order-items/762001/aftersale-reservations"))
                .andRespond(withSuccess("{\"code\":\"409\",\"message\":\"申请数量超过剩余量\"}",
                        MediaType.APPLICATION_JSON));

        assertThrows(BusinessException.class, () -> gateway.reserve(900101L, 762001L, 2L));
        server.verify();
    }

    private TradeOrderItemAfterSaleGateway gateway(final RestClient.Builder builder, final String nonce) {
        return new TradeOrderItemAfterSaleGateway(
                builder, "http://mall-trade:18085", SECRET, new ObjectMapper(), CLOCK, () -> nonce);
    }
}
