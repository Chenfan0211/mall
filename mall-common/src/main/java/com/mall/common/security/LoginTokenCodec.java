package com.mall.common.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.security.MessageDigest;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.util.StringUtils;

public class LoginTokenCodec {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final ObjectMapper objectMapper;
    private final String accessSecret;
    private final String refreshSecret;
    private final RevocationStore revocationStore;
    private final String issuer;
    private final String environmentMode;
    private final String sessionPrefix;

    public static final long DEFAULT_ACCESS_EXPIRES_SECONDS = 30 * 60L;
    public static final long DEFAULT_REFRESH_EXPIRES_SECONDS = 30 * 24 * 60 * 60L;

    public LoginTokenCodec(final ObjectMapper objectMapper, final String secret) {
        this(objectMapper, secret, secret, new InMemoryRevocationStore(), "mall-default", "PROD", "");
    }

    public LoginTokenCodec(
            final ObjectMapper objectMapper,
            final String secret,
            final RevocationStore revocationStore) {
        this(objectMapper, secret, secret, revocationStore, "mall-default", "PROD", "");
    }

    public LoginTokenCodec(
            final ObjectMapper objectMapper,
            final String accessSecret,
            final String refreshSecret,
            final RevocationStore revocationStore) {
        this(objectMapper, accessSecret, refreshSecret, revocationStore, "mall-default", "PROD", "");
    }

    public LoginTokenCodec(
            final ObjectMapper objectMapper,
            final String accessSecret,
            final String refreshSecret,
            final RevocationStore revocationStore,
            final String issuer,
            final String environmentMode,
            final String sessionPrefix) {
        this.objectMapper = objectMapper;
        if (!StringUtils.hasText(accessSecret) || !StringUtils.hasText(refreshSecret)
                || !StringUtils.hasText(issuer) || !StringUtils.hasText(environmentMode)) {
            throw new IllegalArgumentException("登录令牌安全配置不能为空");
        }
        this.accessSecret = accessSecret;
        this.refreshSecret = refreshSecret;
        this.revocationStore = revocationStore == null ? new InMemoryRevocationStore() : revocationStore;
        this.issuer = issuer;
        this.environmentMode = environmentMode;
        this.sessionPrefix = sessionPrefix == null ? "" : sessionPrefix;
    }

    public String encode(final LoginTokenDTO tokenDTO) {
        if (tokenDTO == null) {
            throw new IllegalArgumentException("登录令牌主体不能为空");
        }
        final String tokenUse = StringUtils.hasText(tokenDTO.getTokenUse()) ? tokenDTO.getTokenUse() : "access";
        final long expiresIn = "refresh".equals(tokenUse)
                ? DEFAULT_REFRESH_EXPIRES_SECONDS : DEFAULT_ACCESS_EXPIRES_SECONDS;
        return encode(tokenDTO, tokenUse, expiresIn);
    }

    public String encode(final LoginTokenDTO tokenDTO, final String tokenUse, final long expiresInSeconds) {
        try {
            if (tokenDTO == null) {
                throw new IllegalArgumentException("登录令牌主体不能为空");
            }
            if (!"access".equals(tokenUse) && !"refresh".equals(tokenUse)) {
                throw new IllegalArgumentException("登录令牌用途无效");
            }
            final long now = Instant.now().getEpochSecond();
            tokenDTO.setTokenUse(tokenUse);
            tokenDTO.setJti(StringUtils.hasText(tokenDTO.getJti()) ? tokenDTO.getJti() : UUID.randomUUID().toString());
            tokenDTO.setIat(now);
            tokenDTO.setExp(now + expiresInSeconds);
            tokenDTO.setEnvironmentMode(environmentMode);
            final TokenPayload payload = new TokenPayload();
            payload.setIssuer(issuer);
            payload.setEnvironmentMode(environmentMode);
            payload.setLogin(tokenDTO);
            payload.setTokenUse(tokenUse);
            payload.setJti(tokenDTO.getJti());
            payload.setIat(now);
            payload.setExp(tokenDTO.getExp());
            final String payloadText = base64Url(objectMapper.writeValueAsBytes(payload));
            return payloadText + "." + sign(payloadText);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("登录令牌生成失败", exception);
        }
    }

    public LoginTokenDTO decode(final String token) {
        return decode(token, null);
    }

    public LoginTokenDTO decode(final String token, final String expectedTokenUse) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        final String[] parts = token.split("\\.");
        if (parts.length != 2 || !verifySignature(parts[0], parts[1])) {
            return null;
        }
        try {
            final byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[0]);
            final TokenPayload payload = objectMapper.readValue(payloadBytes, TokenPayload.class);
            if (payload == null || payload.getLogin() == null) {
                return null;
            }
            if (!issuer.equals(payload.getIssuer()) || !environmentMode.equals(payload.getEnvironmentMode())) {
                return null;
            }
            final LoginTokenDTO login = payload.getLogin();
            if (!securityClaimsMatch(payload, login)) {
                return null;
            }
            if (StringUtils.hasText(expectedTokenUse)
                    && !expectedTokenUse.equals(payload.getTokenUse())) {
                return null;
            }
            if (StringUtils.hasText(login.getJti()) && revocationStore.isRevoked(login.getJti())) {
                return null;
            }
            if (login.getExp() != null && login.getExp() <= Instant.now().getEpochSecond()) {
                return null;
            }
            return login;
        } catch (IllegalArgumentException | IOException exception) {
            return null;
        }
    }

    public void revoke(final String jti) {
        revoke(jti, DEFAULT_REFRESH_EXPIRES_SECONDS);
    }

    public void revoke(final String jti, final long ttlSeconds) {
        if (StringUtils.hasText(jti)) {
            revocationStore.revoke(jti, ttlSeconds);
        }
    }

    public void registerSession(final String sessionId, final String refreshJti, final long ttlSeconds) {
        revocationStore.registerSession(sessionId, refreshJti, ttlSeconds);
    }

    public boolean isSessionActive(final String sessionId, final String refreshJti) {
        return revocationStore.isSessionActive(sessionId, refreshJti);
    }

    public boolean rotateSession(final String sessionId, final String oldRefreshJti,
            final String newRefreshJti, final long ttlSeconds) {
        return revocationStore.rotateSession(sessionId, oldRefreshJti, newRefreshJti, ttlSeconds);
    }

    public void revokeSession(final String sessionId, final long ttlSeconds) {
        revocationStore.revokeSession(sessionId, ttlSeconds);
    }

    public String newSessionId() {
        return sessionPrefix + UUID.randomUUID();
    }

    public String getEnvironmentMode() {
        return environmentMode;
    }

    private boolean securityClaimsMatch(final TokenPayload payload, final LoginTokenDTO login) {
        return StringUtils.hasText(payload.getTokenUse())
                && StringUtils.hasText(payload.getJti())
                && payload.getIat() != null
                && payload.getExp() != null
                && StringUtils.hasText(login.getTokenUse())
                && StringUtils.hasText(login.getJti())
                && login.getIat() != null
                && login.getExp() != null
                && environmentMode.equals(login.getEnvironmentMode())
                && payload.getTokenUse().equals(login.getTokenUse())
                && payload.getJti().equals(login.getJti())
                && payload.getIat().equals(login.getIat())
                && payload.getExp().equals(login.getExp());
    }

    private boolean verifySignature(final String payload, final String signature) {
        final String tokenUse = readTokenUse(payload);
        final String signingSecret = "refresh".equals(tokenUse) ? refreshSecret
                : "access".equals(tokenUse) ? accessSecret : null;
        if (signingSecret == null || !StringUtils.hasText(signature)) {
            return false;
        }
        final byte[] expected = sign(payload, signingSecret).getBytes(StandardCharsets.US_ASCII);
        final byte[] actual = signature.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }

    private String sign(final String payload) {
        return sign(payload, "refresh".equals(readTokenUse(payload)) ? refreshSecret : accessSecret);
    }

    private String sign(final String payload, final String signingSecret) {
        try {
            final Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return base64Url(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException exception) {
            throw new IllegalStateException("登录令牌签名失败", exception);
        }
    }

    private String readTokenUse(final String payload) {
        try {
            final byte[] bytes = Base64.getUrlDecoder().decode(payload);
            final TokenPayload tokenPayload = objectMapper.readValue(bytes, TokenPayload.class);
            return tokenPayload == null ? null : tokenPayload.getTokenUse();
        } catch (IOException | IllegalArgumentException exception) {
            return null;
        }
    }

    private String base64Url(final byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static class TokenPayload {

        private String issuer;
        private String environmentMode;
        private Long issuedAt;
        private String tokenUse;
        private String jti;
        private Long iat;
        private Long exp;
        private LoginTokenDTO login;

        public Long getIssuedAt() {
            return issuedAt;
        }

        public void setIssuedAt(final Long issuedAt) {
            this.issuedAt = issuedAt;
        }

        public String getIssuer() { return issuer; }
        public void setIssuer(final String issuer) { this.issuer = issuer; }
        public String getEnvironmentMode() { return environmentMode; }
        public void setEnvironmentMode(final String environmentMode) { this.environmentMode = environmentMode; }

        public String getTokenUse() { return tokenUse; }
        public void setTokenUse(final String tokenUse) { this.tokenUse = tokenUse; }
        public String getJti() { return jti; }
        public void setJti(final String jti) { this.jti = jti; }
        public Long getIat() { return iat; }
        public void setIat(final Long iat) { this.iat = iat; }
        public Long getExp() { return exp; }
        public void setExp(final Long exp) { this.exp = exp; }

        public LoginTokenDTO getLogin() {
            return login;
        }

        public void setLogin(final LoginTokenDTO login) {
            this.login = login;
        }
    }
}
