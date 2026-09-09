package com.mall.operation.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.mall.api.trade.InternalTradeCommandPurpose;
import com.mall.common.exception.BusinessException;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.AuthHeaderNames;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class TradeAfterSaleCommandGatewayTest {

    private static final String SECRET = "round5-test-internal-secret-32-bytes";
    private static final long TIMESTAMP = 1788062400000L;
    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochMilli(TIMESTAMP), ZoneOffset.UTC);

    @Test
    void confirm_signsExactTradeCommandRequest() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final TradeAfterSaleCommandGateway gateway = gateway(builder, "nonce-confirm");
        final String path = "/api/trade/order-items/762001/aftersale-reservations/confirm";

        server.expect(once(), requestTo("http://mall-trade:18085" + path))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(InternalServiceAuthHeaders.SERVICE, "mall-operation-support"))
                .andExpect(header(InternalServiceAuthHeaders.PURPOSE, InternalTradeCommandPurpose.CONFIRM))
                .andExpect(header(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(TIMESTAMP)))
                .andExpect(header(InternalServiceAuthHeaders.NONCE, "nonce-confirm"))
                .andExpect(header(InternalServiceAuthHeaders.SIGNATURE,
                        signature(InternalTradeCommandPurpose.CONFIRM, path, "nonce-confirm",
                                "{\"afterSaleId\":900101,\"qty\":2}")))
                .andExpect(header(AuthHeaderNames.RELAY_SERVICE, "mall-gateway"))
                .andExpect(header(AuthHeaderNames.RELAY_SIGNATURE,
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())))
                .andRespond(withSuccess("{\"code\":\"0\",\"data\":true}", MediaType.APPLICATION_JSON));

        gateway.confirm(900101L, 762001L, 2L);
        server.verify();
    }

    @Test
    void release_signsExactTradeCommandRequest() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final TradeAfterSaleCommandGateway gateway = gateway(builder, "nonce-release");
        final String path = "/api/trade/order-items/762001/aftersale-reservations/release";

        server.expect(once(), requestTo("http://mall-trade:18085" + path))
                .andExpect(header(InternalServiceAuthHeaders.PURPOSE, InternalTradeCommandPurpose.RELEASE))
                .andExpect(header(InternalServiceAuthHeaders.SIGNATURE,
                        signature(InternalTradeCommandPurpose.RELEASE, path, "nonce-release",
                                "{\"afterSaleId\":900101,\"qty\":1}")))
                .andRespond(withSuccess("{\"code\":\"0\",\"data\":true}", MediaType.APPLICATION_JSON));

        gateway.release(900101L, 762001L);
        server.verify();
    }

    @Test
    void refundSuccess_tradeBusinessFailureRemainsRetryableToConsumer() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final TradeAfterSaleCommandGateway gateway = gateway(builder, "nonce-refund");

        server.expect(once(), requestTo(
                        "http://mall-trade:18085/api/trade/order-items/762001/refund-success"))
                .andRespond(withSuccess("{\"code\":\"409\",\"message\":\"Trade 暂不可用\"}",
                        MediaType.APPLICATION_JSON));

        assertThrows(BusinessException.class,
                () -> gateway.recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1"));
        server.verify();
    }

    private TradeAfterSaleCommandGateway gateway(final RestClient.Builder builder, final String nonce) {
        return new TradeAfterSaleCommandGateway(builder, "http://mall-trade:18085", SECRET,
                new ObjectMapper(), CLOCK, () -> nonce);
    }

    private String signature(final String purpose, final String path, final String nonce, final String body) {
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(SECRET);
        return signer.sign("mall-operation-support", purpose, "POST", path, TIMESTAMP, nonce,
                signer.sha256(body.getBytes(StandardCharsets.UTF_8)));
    }
}
