package com.mall.operation.mq;

import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.api.aftersale.InternalAfterSaleCommandPurpose;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.AuthHeaderNames;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AfterSaleReservationReceiptGatewayTest {

    private static final String SECRET = "receipt-test-internal-secret-32-bytes";
    private static final long TIMESTAMP = 1788062400000L;
    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochMilli(TIMESTAMP), ZoneOffset.UTC);

    @Test
    void recordConfirmed_signsTheExactJsonSentToAfterSale() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final AfterSaleReservationReceiptGateway gateway = new AfterSaleReservationReceiptGateway(
                builder, "http://mall-settlement:18086", SECRET, new ObjectMapper(), CLOCK,
                () -> "nonce-receipt");
        final String path = "/api/aftersale/after-sales/767092/reservation-receipt";
        final String body = "{\"confirmed\":true,\"failReason\":null,"
                + "\"idempotentKey\":\"reservation-confirmed:767092:767101\","
                + "\"orderItemId\":767101}";
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(SECRET);
        final String signature = signer.sign("mall-operation-support",
                InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT, "POST", path, TIMESTAMP,
                "nonce-receipt", signer.sha256(body.getBytes(StandardCharsets.UTF_8)));

        server.expect(once(), requestTo("http://mall-settlement:18086" + path))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(InternalServiceAuthHeaders.SERVICE, "mall-operation-support"))
                .andExpect(header(InternalServiceAuthHeaders.PURPOSE,
                        InternalAfterSaleCommandPurpose.RESERVATION_RECEIPT))
                .andExpect(header(InternalServiceAuthHeaders.SIGNATURE, signature))
                .andExpect(header(AuthHeaderNames.RELAY_SERVICE, "mall-gateway"))
                .andExpect(header(AuthHeaderNames.RELAY_SIGNATURE,
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.blankOrNullString())))
                .andExpect(content().string(body))
                .andRespond(withSuccess("{\"code\":\"0\",\"data\":{\"id\":767092}}",
                        MediaType.APPLICATION_JSON));

        gateway.recordConfirmed(767092L, 767101L);
        server.verify();
    }
}
