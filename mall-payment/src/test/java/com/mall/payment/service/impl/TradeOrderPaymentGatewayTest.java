package com.mall.payment.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import com.mall.common.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;

class TradeOrderPaymentGatewayTest {

    @Test
    void markPaid_rejectsBusinessFailureResponse() {
        final RestClient.Builder builder = RestClient.builder();
        final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        final TradeOrderPaymentGateway gateway = new TradeOrderPaymentGateway(builder, "http://trade");
        ReflectionTestUtils.setField(gateway, "relaySecret", "relay-secret-for-test");
        server.expect(requestTo("http://trade/api/trade/orders/ORD-1/mark-paid"))
                .andExpect(method(POST))
                .andRespond(withSuccess("{\"code\":\"409\",\"message\":\"状态冲突\",\"data\":false}",
                        APPLICATION_JSON));

        assertThrows(BusinessException.class, () -> gateway.markPaid("ORD-1", "PAY-1", "IDEM-1"));
        server.verify();
    }
}
