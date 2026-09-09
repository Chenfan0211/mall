package com.mall.trade.service.impl;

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

class WmsInventorySaleGatewayTest {

    @Test
    void saleRecoveryUsesSignedWmsDomainCommand() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final WmsInventorySaleGateway gateway = new WmsInventorySaleGateway(builder, "http://mall-wms:18090");
        ReflectionTestUtils.setField(gateway, "relaySecret", "test-relay-secret");
        server.expect(once(), requestTo("http://mall-wms:18090/api/wms/inventory/locks/ORD-1/confirm-sold"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(AuthHeaderNames.ACCOUNT_ID, "0"))
                .andExpect(header(AuthHeaderNames.AUTHORITIES, "wms:inventory-lock:confirm-sold"))
                .andExpect(header("X-Mall-Relay-Purpose", "gateway-auth-relay"))
                .andExpect(content().json("{\"idempotentKey\":\"retry-sale-1\"}"))
                .andRespond(withSuccess("{\"code\":\"0\",\"message\":\"success\",\"data\":true}",
                        MediaType.APPLICATION_JSON));

        gateway.confirmSold("ORD-1", 0L, "retry-sale-1");
        server.verify();
    }

    @Test
    void releaseRecoveryUsesSignedWmsDomainCommand() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final WmsInventorySaleGateway gateway = new WmsInventorySaleGateway(builder, "http://mall-wms:18090");
        ReflectionTestUtils.setField(gateway, "relaySecret", "test-relay-secret");
        server.expect(once(), requestTo("http://mall-wms:18090/api/wms/inventory/locks/ORD-1/release"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(AuthHeaderNames.ACCOUNT_ID, "0"))
                .andExpect(header(AuthHeaderNames.AUTHORITIES, "wms:inventory-lock:release"))
                .andExpect(header("X-Mall-Relay-Purpose", "gateway-auth-relay"))
                .andExpect(content().json("{\"idempotentKey\":\"retry-release-1\"}"))
                .andRespond(withSuccess("{\"code\":\"0\",\"message\":\"success\",\"data\":true}",
                        MediaType.APPLICATION_JSON));

        gateway.release("ORD-1", 0L, "retry-release-1");
        server.verify();
    }
}
