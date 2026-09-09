package com.mall.job.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.mall.common.security.AuthHeaderNames;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PaymentRefundRetryGatewayImplTest {

    @Test
    void retryCallsSignedPaymentRecoveryCommandAndReturnsDomainCount() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final PaymentRefundRetryGatewayImpl gateway =
                new PaymentRefundRetryGatewayImpl(builder, "http://mall-payment:18086");
        ReflectionTestUtils.setField(gateway, "relaySecret", "test-relay-secret");
        server.expect(once(), requestTo("http://mall-payment:18086/api/payment/refunds/internal/recover"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(AuthHeaderNames.AUTHORITIES, "payment:refund:recover-internal"))
                .andExpect(header("X-Mall-Relay-Purpose", "gateway-auth-relay"))
                .andExpect(content().json("{\"idempotentKey\":\"JOB-REFUND-1\"}"))
                .andRespond(withSuccess("{\"code\":\"0\",\"message\":\"success\",\"data\":2}",
                        MediaType.APPLICATION_JSON));

        assertEquals(2, gateway.retryFailedRefunds("JOB-REFUND-1"));
        server.verify();
    }
}
