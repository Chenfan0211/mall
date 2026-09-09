package com.mall.station.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.api.trade.dto.OrderItemDTO;
import com.mall.common.security.AuthHeaderRelaySignature;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.station.config.SecurityConfig;
import com.mall.station.security.StationAuthorization;
import com.mall.station.service.StationFailureAuditService;
import com.mall.station.service.StationOrderService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StationOrderController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, StationAuthorization.class})
@ActiveProfiles("sandbox")
@TestPropertySource(properties = {
        "mall.security.internal-relay-secret=station-relay-contract-secret",
        "mall.station.write.pickup-enabled=true"
})
class StationPickupSecurityContractTest {

    private static final String PATH = "/api/station/orders/761005/items/762005/pickup";
    private static final String BODY = "{\"pickedQty\":1,\"deliveryStationId\":786102,"
            + "\"idempotentKey\":\"PICKUP-762005\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StationOrderService stationOrderService;

    @MockBean
    private StationFailureAuditService stationFailureAuditService;

    @BeforeEach
    void stubService() {
        GatewayAuthenticationFilter.configureNonceStore((key, ttl) -> true);
        when(stationOrderService.confirmPickup(eq(761005L), eq(762005L), any()))
                .thenReturn(new OrderItemDTO());
    }

    @Test
    void pickup_withoutAuthentication_cannotReachService() throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().is4xxClientError());

        verify(stationOrderService, never()).confirmPickup(eq(761005L), eq(762005L), any());
    }

    @Test
    void pickup_withoutRequiredAuthority_cannotReachService() throws Exception {
        mockMvc.perform(authenticatedRequest("station:order:view"))
                .andExpect(status().isForbidden());

        verify(stationOrderService, never()).confirmPickup(eq(761005L), eq(762005L), any());
    }

    @Test
    void pickup_withLegacyAuthority_cannotReachService() throws Exception {
        mockMvc.perform(authenticatedRequest("station:order:pickup-confirm"))
                .andExpect(status().isForbidden());

        verify(stationOrderService, never()).confirmPickup(eq(761005L), eq(762005L), any());
    }

    @Test
    void pickup_withMallSubjectAndRequiredAuthority_reachesService() throws Exception {
        mockMvc.perform(authenticatedRequest("station:order:pickup"))
                .andExpect(status().isOk());

        verify(stationOrderService).confirmPickup(eq(761005L), eq(762005L), any());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder authenticatedRequest(
            final String authority) {
        final Map<String, String> identity = new LinkedHashMap<>();
        identity.put(AuthHeaderNames.ACCOUNT_ID, "700012");
        identity.put(AuthHeaderNames.SUBJECT_TYPE, "4");
        identity.put(AuthHeaderNames.SUBJECT_ID, "720001");
        identity.put(AuthHeaderNames.USERNAME, null);
        identity.put(AuthHeaderNames.PORTAL_CODE, "role-workbench-h5");
        identity.put(AuthHeaderNames.AUTHORITIES, authority);
        identity.put(AuthHeaderNames.ALL_PLATFORM, null);
        identity.put(AuthHeaderNames.CITY_IDS, null);
        identity.put(AuthHeaderNames.SUPPLIER_IDS, null);
        identity.put(AuthHeaderNames.STATION_IDS, "720001");
        identity.put(AuthHeaderNames.WAREHOUSE_IDS, null);
        identity.put(AuthHeaderNames.DRIVER_IDS, null);
        identity.put(AuthHeaderNames.LEADER_IDS, null);

        final InternalServiceRequestSigner signer =
                new InternalServiceRequestSigner("station-relay-contract-secret");
        final String bodyDigest = signer.sha256(BODY.getBytes(StandardCharsets.UTF_8));
        final String identityAndBodyDigest = signer.sha256((AuthHeaderRelaySignature.identityDigest(identity)
                + ":" + bodyDigest).getBytes(StandardCharsets.UTF_8));
        final long timestamp = Instant.now().getEpochSecond();
        final String nonce = UUID.randomUUID().toString();
        final String signature = signer.sign("mall-gateway", "gateway-auth-relay", "POST", PATH,
                timestamp, nonce, identityAndBodyDigest);

        return post(PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY)
                .header(AuthHeaderNames.ACCOUNT_ID, "700012")
                .header(AuthHeaderNames.SUBJECT_TYPE, "4")
                .header(AuthHeaderNames.SUBJECT_ID, "720001")
                .header(AuthHeaderNames.PORTAL_CODE, "role-workbench-h5")
                .header(AuthHeaderNames.AUTHORITIES, authority)
                .header(AuthHeaderNames.STATION_IDS, "720001")
                .header(AuthHeaderNames.RELAY_SERVICE, "mall-gateway")
                .header(AuthHeaderNames.RELAY_PURPOSE, "gateway-auth-relay")
                .header(AuthHeaderNames.RELAY_TIMESTAMP, String.valueOf(timestamp))
                .header(AuthHeaderNames.RELAY_NONCE, nonce)
                .header(AuthHeaderNames.RELAY_BODY_SHA256, bodyDigest)
                .header(AuthHeaderNames.RELAY_SIGNATURE, signature);
    }
}
