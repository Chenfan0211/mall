package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class LoginTokenCodecTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void encodeAndDecode_withSameSecret_returnsLoginToken() {
        final LoginTokenDTO loginToken = new LoginTokenDTO();
        loginToken.setAccountId(700001L);
        loginToken.setUsername("test_platform_admin");
        loginToken.setPortalCode("admin");
        loginToken.setAuthorities(List.of("system:menu:view", "wms:inbound:view"));
        loginToken.setAllPlatform(true);
        loginToken.setWarehouseIds(List.of(50001L));
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper, "test-secret-32-characters-value");

        final String encoded = codec.encode(loginToken);
        final LoginTokenDTO decoded = codec.decode(encoded);

        assertEquals(700001L, decoded.getAccountId());
        assertEquals("admin", decoded.getPortalCode());
        assertTrue(decoded.getAuthorities().contains("system:menu:view"));
        assertTrue(decoded.isAllPlatform());
        assertTrue(decoded.getWarehouseIds().contains(50001L));
    }

    @Test
    void decode_withDifferentSecret_returnsNull() {
        final LoginTokenDTO loginToken = new LoginTokenDTO();
        loginToken.setAccountId(700001L);
        final String encoded = new LoginTokenCodec(objectMapper, "test-secret-32-characters-value").encode(loginToken);

        final LoginTokenDTO decoded =
                new LoginTokenCodec(objectMapper, "another-secret-32-characters-val").decode(encoded);

        assertNull(decoded);
    }

    @Test
    void constructor_blankSecret_throwException() {
        assertThrows(IllegalArgumentException.class, () -> new LoginTokenCodec(objectMapper, ""));
    }

    @Test
    void encode_setsUsageAndIssuedExpiryClaims() {
        final LoginTokenDTO token = new LoginTokenDTO();
        token.setAccountId(1L);
        token.setTokenUse("access");

        final LoginTokenDTO decoded = new LoginTokenCodec(objectMapper, "test-secret-32-characters-value")
                .decode(new LoginTokenCodec(objectMapper, "test-secret-32-characters-value").encode(token));

        assertEquals("access", decoded.getTokenUse());
        assertNotNull(decoded.getJti());
        assertNotNull(decoded.getIat());
        assertNotNull(decoded.getExp());
        assertTrue(decoded.getExp() > decoded.getIat());
    }

    @Test
    void decode_expiredToken_returnsNull() {
        final LoginTokenDTO token = new LoginTokenDTO();
        token.setAccountId(1L);
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper, "test-secret-32-characters-value");

        final String encoded = codec.encode(token, "access", -1L);

        assertNull(codec.decode(encoded));
    }

    @Test
    void decode_expectedUse_rejectsMissingOrDifferentUse() {
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper, "access-secret-32-characters-value",
                "refresh-secret-32-characters-value", null);
        final LoginTokenDTO token = new LoginTokenDTO();
        token.setAccountId(1L);
        final String access = codec.encode(token, "access", 3600L);

        assertNull(codec.decode(access, "refresh"));
        assertEquals("access", codec.decode(access, "access").getTokenUse());
    }

    @Test
    void decode_refreshTokenSignedWithAccessSecret_returnsNull() throws Exception {
        final ObjectMapper mapper = new ObjectMapper();
        final LoginTokenCodec codec = new LoginTokenCodec(mapper,
                "access-secret-32-characters-value", "refresh-secret-32-characters-value", null);
        final LoginTokenDTO login = new LoginTokenDTO();
        login.setAccountId(1L);
        final String accessToken = codec.encode(login, "access", 3600L);
        final String payload = accessToken.substring(0, accessToken.indexOf('.'));
        final byte[] payloadJson = Base64.getUrlDecoder().decode(payload);
        final LoginTokenCodec.TokenPayload tokenPayload = mapper.readValue(payloadJson, LoginTokenCodec.TokenPayload.class);
        tokenPayload.setTokenUse("refresh");
        tokenPayload.getLogin().setTokenUse("refresh");
        final String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mapper.writeValueAsBytes(tokenPayload));
        final Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("access-secret-32-characters-value".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        final String forged = forgedPayload + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(forgedPayload.getBytes(StandardCharsets.UTF_8)));

        assertNull(codec.decode(forged, "refresh"));
    }

    @Test
    void encode_invalidUseOrExpiry_throwsException() {
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper, "test-secret-32-characters-value");
        final LoginTokenDTO token = new LoginTokenDTO();
        token.setAccountId(1L);

        assertThrows(IllegalArgumentException.class, () -> codec.encode(token, "other", 60L));
    }

    @Test
    void revoke_jti_makesTokenUndecodable() {
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper, "test-secret-32-characters-value");
        final LoginTokenDTO token = new LoginTokenDTO();
        token.setAccountId(1L);
        final String encoded = codec.encode(token, "refresh", 3600L);
        final LoginTokenDTO decoded = codec.decode(encoded, "refresh");

        codec.revoke(decoded.getJti());

        assertNull(codec.decode(encoded, "refresh"));
    }

    @Test
    void decode_rejectsAccessSignedPayloadWhenInnerTokenUseIsRefresh() throws Exception {
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper,
                "access-secret-32-characters-value", "refresh-secret-32-characters-value", null);
        final String encoded = codec.encode(token(), "access", 300L);
        final LoginTokenCodec.TokenPayload payload = payload(encoded);
        payload.getLogin().setTokenUse("refresh");

        assertNull(codec.decode(resign(payload, "access-secret-32-characters-value")));
    }

    @Test
    void decode_rejectsPayloadWhenTopLevelAndInnerSecurityClaimsDiffer() throws Exception {
        final LoginTokenCodec codec = new LoginTokenCodec(objectMapper,
                "access-secret-32-characters-value", "refresh-secret-32-characters-value", null);

        final LoginTokenCodec.TokenPayload tokenUseMismatch = payload(codec.encode(token(), "access", 300L));
        tokenUseMismatch.setTokenUse("refresh");
        assertNull(codec.decode(resign(tokenUseMismatch, "refresh-secret-32-characters-value")));

        final LoginTokenCodec.TokenPayload jtiMismatch = payload(codec.encode(token(), "access", 300L));
        jtiMismatch.getLogin().setJti("different-jti");
        assertNull(codec.decode(resign(jtiMismatch, "access-secret-32-characters-value")));

        final LoginTokenCodec.TokenPayload iatMismatch = payload(codec.encode(token(), "access", 300L));
        iatMismatch.getLogin().setIat(iatMismatch.getIat() + 1L);
        assertNull(codec.decode(resign(iatMismatch, "access-secret-32-characters-value")));

        final LoginTokenCodec.TokenPayload expMismatch = payload(codec.encode(token(), "access", 300L));
        expMismatch.getLogin().setExp(expMismatch.getExp() + 1L);
        assertNull(codec.decode(resign(expMismatch, "access-secret-32-characters-value")));

        final LoginTokenCodec.TokenPayload environmentMismatch = payload(codec.encode(token(), "access", 300L));
        environmentMismatch.getLogin().setEnvironmentMode("SANDBOX");
        assertNull(codec.decode(resign(environmentMismatch, "access-secret-32-characters-value")));
    }

    private LoginTokenDTO token() {
        final LoginTokenDTO token = new LoginTokenDTO();
        token.setAccountId(1L);
        return token;
    }

    private LoginTokenCodec.TokenPayload payload(final String encoded) throws Exception {
        return objectMapper.readValue(Base64.getUrlDecoder().decode(encoded.substring(0, encoded.indexOf('.'))),
                LoginTokenCodec.TokenPayload.class);
    }

    private String resign(final LoginTokenCodec.TokenPayload payload, final String secret) throws Exception {
        final String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(objectMapper.writeValueAsBytes(payload));
        final Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return encodedPayload + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal(encodedPayload.getBytes(StandardCharsets.UTF_8)));
    }
}
