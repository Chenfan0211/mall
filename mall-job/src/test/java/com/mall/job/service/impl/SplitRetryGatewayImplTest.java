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

class SplitRetryGatewayImplTest {

    @Test
    void retryCallsSignedFinanceRecoveryCommand() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final SplitRetryGatewayImpl gateway = new SplitRetryGatewayImpl(builder, "http://mall-finance:18089");
        ReflectionTestUtils.setField(gateway, "relaySecret", "test-relay-secret");
        server.expect(once(), requestTo(
                        "http://mall-finance:18089/api/finance/commissions/splits/internal/recover"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(AuthHeaderNames.AUTHORITIES, "finance:split:recover-internal"))
                .andExpect(content().json("{\"idempotentKey\":\"JOB-SPLIT-1\"}"))
                .andRespond(withSuccess("{\"code\":\"0\",\"message\":\"success\",\"data\":3}",
                        MediaType.APPLICATION_JSON));

        assertEquals(3, gateway.retryFailedSplits("JOB-SPLIT-1"));
        server.verify();
    }
}
