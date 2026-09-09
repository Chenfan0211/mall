package com.mall.gateway.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.LoginTokenCodec;
import com.mall.common.security.LoginTokenDTO;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class AuthHeaderRelayFilterTest {

    private final LoginTokenCodec loginTokenCodec =
            new LoginTokenCodec(new ObjectMapper(), "test-secret-32-characters-value");
    private final AuthHeaderRelayFilter filter = new AuthHeaderRelayFilter(loginTokenCodec);

    @Test
    void filter_withoutValidToken_rejectsProtectedApi() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/wms/inbound/orders")
                .header(AuthHeaderNames.ACCOUNT_ID, "999999")
                .header(AuthHeaderNames.AUTHORITIES, "wms:inbound:view")
                .build());
        final AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        filter.filter(exchange, nextExchange -> {
            forwardedExchange.set(nextExchange);
            return Mono.empty();
        }).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
        assertNull(forwardedExchange.get());
    }

    @Test
    void filter_withSignedToken_setsMallHeadersFromToken() {
        final LoginTokenDTO tokenDTO = new LoginTokenDTO();
        tokenDTO.setAccountId(700007L);
        tokenDTO.setUsername("test_wms_supervisor");
        tokenDTO.setPortalCode("wms-admin");
        tokenDTO.setAuthorities(List.of("wms:inbound:view", "wms:delivery:view"));
        tokenDTO.setWarehouseIds(List.of(50001L));
        final String token = loginTokenCodec.encode(tokenDTO);
        final MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/wms/inbound/orders")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(AuthHeaderNames.ACCOUNT_ID, "999999")
                .build());
        final AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        filter.filter(exchange, nextExchange -> {
            forwardedExchange.set(nextExchange);
            return Mono.empty();
        }).block();

        assertEquals("700007", forwardedExchange.get().getRequest().getHeaders().getFirst(AuthHeaderNames.ACCOUNT_ID));
        assertEquals("wms-admin", forwardedExchange.get().getRequest().getHeaders().getFirst(AuthHeaderNames.PORTAL_CODE));
        assertEquals("50001", forwardedExchange.get().getRequest().getHeaders().getFirst(AuthHeaderNames.WAREHOUSE_IDS));
    }

    @Test
    void filter_removesClientRelayPurposeBeforeForwarding() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/catalog/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + loginTokenCodec.encode(loginUser()))
                        .header(AuthHeaderNames.RELAY_PURPOSE, "client-forged-purpose")
                        .build());
        final AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        filter.filter(exchange, nextExchange -> {
            forwardedExchange.set(nextExchange);
            return Mono.empty();
        }).block();

        assertNull(forwardedExchange.get().getRequest().getHeaders()
                .getFirst(AuthHeaderNames.RELAY_PURPOSE));
    }

    @Test
    void filter_withoutToken_rejectsProtectedApiWith401() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/user/orders").build());
        final AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        filter.filter(exchange, nextExchange -> {
            forwardedExchange.set(nextExchange);
            return Mono.empty();
        }).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
        assertNull(forwardedExchange.get());
    }

    @Test
    void filter_wechatPaymentNotification_withoutToken_isPublic() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/payment/wechat/transactions/notify").build());
        final AtomicReference<ServerWebExchange> forwardedExchange = new AtomicReference<>();

        filter.filter(exchange, nextExchange -> {
            forwardedExchange.set(nextExchange);
            return Mono.empty();
        }).block();

        assertNull(exchange.getResponse().getStatusCode());
        assertEquals("/api/payment/wechat/transactions/notify",
                forwardedExchange.get().getRequest().getPath().value());
    }

    @Test
    void filter_simulatedTradeCallback_withoutToken_isProtected() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/payment/trades/callback").build());
        filter.filter(exchange, nextExchange -> Mono.empty()).block();
        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void filter_legacyPrepay_withoutToken_isProtected() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/payment/wechat/prepay").build());
        filter.filter(exchange, nextExchange -> Mono.empty()).block();
        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }
    @Test
    void filter_logout_withoutToken_isProtected() {
        final MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/auth/logout").build());
        filter.filter(exchange, nextExchange -> Mono.empty()).block();
        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    private LoginTokenDTO loginUser() {
        final LoginTokenDTO tokenDTO = new LoginTokenDTO();
        tokenDTO.setAccountId(700007L);
        tokenDTO.setUsername("test_wms_supervisor");
        tokenDTO.setPortalCode("wms-admin");
        tokenDTO.setAuthorities(List.of("catalog:product:view"));
        return tokenDTO;
    }
}
