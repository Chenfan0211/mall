package com.mall.station.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.mall.common.page.PageResult;
import com.mall.common.security.AuthHeaderNames;
import com.mall.common.security.AuthHeaderRelaySignature;
import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceRequestSigner;
import com.mall.common.web.GlobalExceptionHandler;
import com.mall.station.config.SecurityConfig;
import com.mall.station.security.StationAuthorization;
import com.mall.station.service.StationBaseService;
import com.mall.station.service.StationFailureAuditService;
import com.mall.station.service.StationFinanceService;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({StationBaseController.class, StationFinanceController.class, StationOrderController.class,
        StationLeaveManagementController.class})
@Import({SecurityConfig.class, StationAuthorization.class, GlobalExceptionHandler.class})
@ActiveProfiles("sandbox")
@TestPropertySource(properties = "mall.security.internal-relay-secret=station-authorization-contract-secret")
class StationAuthorizationContractTest {

    private static final String BASE_PATH = "/api/station/base/stations";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StationBaseService stationBaseService;

    @MockBean
    private StationFinanceService stationFinanceService;

    @MockBean
    private StationOrderService stationOrderService;

    @MockBean
    private StationFailureAuditService stationFailureAuditService;

    @BeforeEach
    void setUp() {
        GatewayAuthenticationFilter.configureNonceStore((key, ttl) -> true);
        when(stationBaseService.pageStations(any())).thenReturn(PageResult.of(0L, java.util.List.of()));
    }

    @Test
    void stationBase_withoutResourceAuthority_isForbidden() throws Exception {
        mockMvc.perform(signedGet(BASE_PATH, "role-workbench-h5", 4L, "720001", "station:order:view"))
                .andExpect(status().isForbidden());

        verify(stationBaseService, never()).pageStations(any());
    }

    @Test
    void stationBase_fromWrongPortal_isForbidden() throws Exception {
        mockMvc.perform(signedGet(BASE_PATH, "admin", 4L, "720001", "station:base:view"))
                .andExpect(status().isForbidden());

        verify(stationBaseService, never()).pageStations(any());
    }

    @Test
    void stationBase_fromSupplierSubject_isForbidden() throws Exception {
        mockMvc.perform(signedGet(BASE_PATH, "role-workbench-h5", 2L, "720001", "station:base:view"))
                .andExpect(status().isForbidden());

        verify(stationBaseService, never()).pageStations(any());
    }

    @Test
    void stationBase_withEmptyStationAndLeaderScope_isForbidden() throws Exception {
        mockMvc.perform(signedGet(BASE_PATH, "role-workbench-h5", 4L, null, "station:base:view"))
                .andExpect(status().isForbidden());

        verify(stationBaseService, never()).pageStations(any());
    }

    @Test
    void stationBase_withTrustedSubjectAuthorityAndScope_reachesService() throws Exception {
        mockMvc.perform(signedGet(BASE_PATH, "role-workbench-h5", 4L, "720001", "station:base:view"))
                .andExpect(status().isOk());

        verify(stationBaseService).pageStations(any());
    }

    @Test
    void stationLeaveManagement_withAdminAuthority_reachesService() throws Exception {
        when(stationBaseService.pageLeaves(any())).thenReturn(PageResult.of(0L, java.util.List.of()));

        mockMvc.perform(signedGet("/api/station/management/leaves", "admin", 1L, null,
                        "station:leader-audit:view"))
                .andExpect(status().isOk());

        verify(stationBaseService).pageLeaves(any());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder signedGet(
            final String path,
            final String portalCode,
            final Long subjectType,
            final String stationIds,
            final String authority) {
        final Map<String, String> identity = new LinkedHashMap<>();
        identity.put(AuthHeaderNames.ACCOUNT_ID, "700012");
        identity.put(AuthHeaderNames.SUBJECT_TYPE, String.valueOf(subjectType));
        identity.put(AuthHeaderNames.SUBJECT_ID, "720001");
        identity.put(AuthHeaderNames.USERNAME, null);
        identity.put(AuthHeaderNames.PORTAL_CODE, portalCode);
        identity.put(AuthHeaderNames.AUTHORITIES, authority);
        identity.put(AuthHeaderNames.ALL_PLATFORM, null);
        identity.put(AuthHeaderNames.CITY_IDS, null);
        identity.put(AuthHeaderNames.SUPPLIER_IDS, null);
        identity.put(AuthHeaderNames.STATION_IDS, stationIds);
        identity.put(AuthHeaderNames.WAREHOUSE_IDS, null);
        identity.put(AuthHeaderNames.DRIVER_IDS, null);
        identity.put(AuthHeaderNames.LEADER_IDS, null);

        final InternalServiceRequestSigner signer =
                new InternalServiceRequestSigner("station-authorization-contract-secret");
        final String bodyDigest = signer.sha256(new byte[0]);
        final String identityAndBodyDigest = signer.sha256((AuthHeaderRelaySignature.identityDigest(identity)
                + ":" + bodyDigest).getBytes(StandardCharsets.UTF_8));
        final long timestamp = Instant.now().getEpochSecond();
        final String nonce = UUID.randomUUID().toString();
        final String signature = signer.sign("mall-gateway", "gateway-auth-relay", "GET", path,
                timestamp, nonce, identityAndBodyDigest);

        final var request = get(path)
                .header(AuthHeaderNames.ACCOUNT_ID, "700012")
                .header(AuthHeaderNames.SUBJECT_TYPE, String.valueOf(subjectType))
                .header(AuthHeaderNames.SUBJECT_ID, "720001")
                .header(AuthHeaderNames.PORTAL_CODE, portalCode)
                .header(AuthHeaderNames.AUTHORITIES, authority)
                .header(AuthHeaderNames.RELAY_SERVICE, "mall-gateway")
                .header(AuthHeaderNames.RELAY_PURPOSE, "gateway-auth-relay")
                .header(AuthHeaderNames.RELAY_TIMESTAMP, String.valueOf(timestamp))
                .header(AuthHeaderNames.RELAY_NONCE, nonce)
                .header(AuthHeaderNames.RELAY_BODY_SHA256, bodyDigest)
                .header(AuthHeaderNames.RELAY_SIGNATURE, signature);
        if (stationIds != null) {
            request.header(AuthHeaderNames.STATION_IDS, stationIds);
        }
        return request;
    }
}
