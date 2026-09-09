package com.mall.trade.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.trade.InternalTradeCommandPurpose;
import com.mall.common.page.PageResult;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.InternalServiceAuthHeaders;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.security.MallDataPermissionHandler;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.trade.config.SecurityConfig;
import com.mall.trade.mapper.OrdOrderItemMapper;
import com.mall.trade.service.OrderItemService;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.schema.Table;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(value = OrderItemController.class, properties = {
        "mall.internal-auth.caller-secrets.mall-user=mall-user-test-internal-secret-32-bytes",
        "mall.internal-auth.caller-secrets.mall-operation-support=operation-test-internal-secret-32-bytes"
})
@AutoConfigureMockMvc
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class InternalTradeCommandSecurityTest {

    private static final String USER_SECRET = "mall-user-test-internal-secret-32-bytes";
    private static final String OPERATION_SECRET = "operation-test-internal-secret-32-bytes";
    private static final String RESERVE_PATH = "/api/trade/order-items/762001/aftersale-reservations";
    private static final String RELEASE_PATH =
            "/api/trade/order-items/762001/aftersale-reservations/release";
    private static final String REFUND_SUCCESS_PATH = "/api/trade/order-items/762001/refund-success";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private OrderItemService orderItemService;

    @MockBean
    private InternalServiceNonceReplayGuard replayGuard;

    @org.junit.jupiter.api.BeforeEach
    void allowFreshNonce() {
        when(replayGuard.accept(anyString(), anyString(), anyLong(), anyLong())).thenReturn(true);
    }

    @Test
    void reserve_missingSignatureEvenWithForgedGatewayHeaders_isRejected() throws Exception {
        mockMvc.perform(post(RESERVE_PATH)
                        .header(AuthHeaderNames.ACCOUNT_ID, "0")
                        .header(AuthHeaderNames.USERNAME, "mall-user")
                        .header(AuthHeaderNames.AUTHORITIES, "trade:order-item:aftersale-reserve")
                        .header(AuthHeaderNames.ALL_PLATFORM, "true")
                        .contentType("application/json")
                        .content("{\"afterSaleId\":900101,\"qty\":2}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reserve_validSignatureFromWrongService_isRejected() throws Exception {
        mockMvc.perform(signed(post(RESERVE_PATH), "mall-payment", InternalTradeCommandPurpose.RESERVE,
                        RESERVE_PATH, "nonce-wrong-service", "{\"afterSaleId\":900101,\"qty\":2}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reserve_operationSupportSecretCannotImpersonateMallUser() throws Exception {
        final String body = "{\"afterSaleId\":900101,\"qty\":2}";
        mockMvc.perform(signed(post(RESERVE_PATH), "mall-user", InternalTradeCommandPurpose.RESERVE,
                        RESERVE_PATH, "nonce-wrong-key", body, OPERATION_SECRET))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reserve_bodyChangedAfterSigning_isRejected() throws Exception {
        final String signedBody = "{\"afterSaleId\":900101,\"qty\":2}";
        final String tamperedBody = "{\"afterSaleId\":900101,\"qty\":3}";
        mockMvc.perform(signedHeaders(post(RESERVE_PATH), "mall-user", InternalTradeCommandPurpose.RESERVE,
                        RESERVE_PATH, "nonce-tampered", signedBody, USER_SECRET, Instant.now().toEpochMilli())
                        .contentType("application/json").content(tamperedBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reserve_validServiceIdentity_bypassesOnlyReserveMapperStatement() throws Exception {
        when(orderItemService.reserveAfterSaleQty(900101L, 762001L, 2L)).thenAnswer(invocation -> {
            final MallDataPermissionHandler handler = new MallDataPermissionHandler();
            final Expression commandScope = handler.getSqlSegment(new Table("ord_order_item"), null,
                    OrdOrderItemMapper.class.getName() + ".reserveAfterSaleQty");
            final Expression unrelatedScope = handler.getSqlSegment(new Table("ord_order_item"), null,
                    OrdOrderItemMapper.class.getName() + ".selectById");
            assertNull(commandScope);
            assertEquals("1 = 0", unrelatedScope.toString());
            return true;
        });

        mockMvc.perform(signed(post(RESERVE_PATH), "mall-user", InternalTradeCommandPurpose.RESERVE,
                        RESERVE_PATH, "nonce-valid-reserve", "{\"afterSaleId\":900101,\"qty\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));

        verify(orderItemService).reserveAfterSaleQty(900101L, 762001L, 2L);
    }

    @Test
    void reserve_replayedNonce_isRejectedBeforeSecondCommand() throws Exception {
        when(orderItemService.reserveAfterSaleQty(900101L, 762001L, 2L)).thenReturn(true);
        final long timestamp = Instant.now().toEpochMilli();
        when(replayGuard.accept(org.mockito.ArgumentMatchers.eq("mall-user"),
                org.mockito.ArgumentMatchers.eq("nonce-replay"),
                org.mockito.ArgumentMatchers.eq(timestamp), anyLong())).thenReturn(true, false);
        final MockHttpServletRequestBuilder first = signed(post(RESERVE_PATH), "mall-user",
                InternalTradeCommandPurpose.RESERVE, RESERVE_PATH, "nonce-replay",
                "{\"afterSaleId\":900101,\"qty\":2}", timestamp);
        final MockHttpServletRequestBuilder replay = signed(post(RESERVE_PATH), "mall-user",
                InternalTradeCommandPurpose.RESERVE, RESERVE_PATH, "nonce-replay",
                "{\"afterSaleId\":900101,\"qty\":2}", timestamp);

        mockMvc.perform(first).andExpect(status().isOk());
        mockMvc.perform(replay).andExpect(status().isUnauthorized());
    }

    @Test
    void release_validOperationSupportIdentity_bypassesOnlyReleaseMapperStatement() throws Exception {
        when(orderItemService.releaseAfterSaleQty(900101L, 762001L)).thenAnswer(invocation -> {
            final MallDataPermissionHandler handler = new MallDataPermissionHandler();
            final Expression commandScope = handler.getSqlSegment(new Table("ord_order_item"), null,
                    OrdOrderItemMapper.class.getName() + ".releaseAfterSaleQty");
            final Expression unrelatedScope = handler.getSqlSegment(new Table("ord_order_item"), null,
                    OrdOrderItemMapper.class.getName() + ".consumeReservedQty");
            assertNull(commandScope);
            assertEquals("1 = 0", unrelatedScope.toString());
            return true;
        });

        mockMvc.perform(signed(post(RELEASE_PATH), "mall-operation-support",
                        InternalTradeCommandPurpose.RELEASE, RELEASE_PATH, "nonce-valid-release",
                        "{\"afterSaleId\":900101,\"qty\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));

        verify(orderItemService).releaseAfterSaleQty(900101L, 762001L);
    }

    @Test
    void refundSuccess_validOperationSupportIdentity_bypassesOnlyConsumeMapperStatement() throws Exception {
        when(orderItemService.recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1"))
                .thenAnswer(invocation -> {
                    final MallDataPermissionHandler handler = new MallDataPermissionHandler();
                    final Expression commandScope = handler.getSqlSegment(new Table("ord_order_item"), null,
                            OrdOrderItemMapper.class.getName() + ".consumeReservedQty");
                    final Expression unrelatedScope = handler.getSqlSegment(new Table("ord_order_item"), null,
                            OrdOrderItemMapper.class.getName() + ".releaseAfterSaleQty");
                    assertNull(commandScope);
                    assertEquals("1 = 0", unrelatedScope.toString());
                    return true;
                });

        mockMvc.perform(signed(post(REFUND_SUCCESS_PATH), "mall-operation-support",
                        InternalTradeCommandPurpose.REFUND_SUCCESS,
                        REFUND_SUCCESS_PATH, "nonce-valid-refund",
                        "{\"afterSaleId\":900101,\"refundQty\":2,"
                                + "\"refundNo\":\"RF_ORDER_ITEM_1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));

        verify(orderItemService).recordRefundSuccess(900101L, 762001L, 2L, "RF_ORDER_ITEM_1");
    }

    @Test
    void pageOrderItems_normalGatewayRequest_keepsCityDataPermission() throws Exception {
        when(orderItemService.pageOrderItems(any())).thenAnswer(invocation -> {
            final Expression scope = new MallDataPermissionHandler().getSqlSegment(
                    new Table("ord_order_item"), null,
                    OrdOrderItemMapper.class.getName() + ".selectPage");
            assertTrue(scope.toString().contains("city_id IN (440100)"));
            return PageResult.of(0L, List.of());
        });

        mockMvc.perform(get("/api/trade/order-items")
                        .header(AuthHeaderNames.ACCOUNT_ID, "700001")
                        .header(AuthHeaderNames.USERNAME, "city-operator")
                        .header(AuthHeaderNames.AUTHORITIES, "trade:order-item:view")
                        .header(AuthHeaderNames.CITY_IDS, "440100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"));
    }

    private MockHttpServletRequestBuilder signed(final MockHttpServletRequestBuilder request,
            final String service, final String purpose, final String path, final String nonce, final String body) {
        return signed(request, service, purpose, path, nonce, body, Instant.now().toEpochMilli());
    }

    private MockHttpServletRequestBuilder signed(final MockHttpServletRequestBuilder request,
            final String service, final String purpose, final String path, final String nonce,
            final String body, final long timestamp) {
        final String secret = "mall-operation-support".equals(service) ? OPERATION_SECRET : USER_SECRET;
        return signedHeaders(request, service, purpose, path, nonce, body, secret, timestamp)
                .contentType("application/json").content(body);
    }

    private MockHttpServletRequestBuilder signed(final MockHttpServletRequestBuilder request,
            final String service, final String purpose, final String path, final String nonce,
            final String body, final String secret) {
        return signedHeaders(request, service, purpose, path, nonce, body, secret,
                Instant.now().toEpochMilli()).contentType("application/json").content(body);
    }

    private MockHttpServletRequestBuilder signedHeaders(final MockHttpServletRequestBuilder request,
            final String service, final String purpose, final String path, final String nonce,
            final String body, final String secret, final long timestamp) {
        final InternalServiceRequestSigner signer = new InternalServiceRequestSigner(secret);
        final String bodySha256 = signer.sha256(body.getBytes(StandardCharsets.UTF_8));
        final String signature = signer.sign(service, purpose, "POST", path, timestamp, nonce, bodySha256);
        return request.header(InternalServiceAuthHeaders.SERVICE, service)
                .header(InternalServiceAuthHeaders.PURPOSE, purpose)
                .header(InternalServiceAuthHeaders.TIMESTAMP, String.valueOf(timestamp))
                .header(InternalServiceAuthHeaders.NONCE, nonce)
                .header(InternalServiceAuthHeaders.SIGNATURE, signature);
    }
}
