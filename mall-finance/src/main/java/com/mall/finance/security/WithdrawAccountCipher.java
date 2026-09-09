package com.mall.finance.security;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** Encrypts payout account numbers at rest; ciphertext format is base64(iv || ciphertext). */
@Component
public class WithdrawAccountCipher {

    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String ALGORITHM = "AES";
    private static final String VERSION_PREFIX = "v1.";

    @Value("${mall.finance.withdraw-account-encryption-key:}")
    private String base64Key;

    @Value("${spring.profiles.active:test}")
    private String activeProfile = "test";

    private SecretKeySpec key;

    @PostConstruct
    void initialize() {
        if (!StringUtils.hasText(base64Key)) {
            if (isProduction()) {
                throw new IllegalStateException("生产环境必须配置 mall.finance.withdraw-account-encryption-key");
            }
            return;
        }
        final byte[] decoded = Base64.getDecoder().decode(base64Key);
        if (decoded.length != 16 && decoded.length != 24 && decoded.length != 32) {
            throw new IllegalStateException("提现账号加密密钥必须是 Base64 编码的 AES 密钥");
        }
        key = new SecretKeySpec(decoded, ALGORITHM);
    }

    public String encrypt(final String plaintext) {
        if (!StringUtils.hasText(plaintext)) {
            return plaintext;
        }
        ensureConfigured();
        try {
            final byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            new SecureRandom().nextBytes(iv);
            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            final byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            final byte[] payload = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(encrypted, 0, payload, iv.length, encrypted.length);
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(payload);
        } catch (Exception ex) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "收款账号加密失败");
        }
    }

    public String decrypt(final String ciphertext) {
        if (!StringUtils.hasText(ciphertext)) {
            return ciphertext;
        }
        ensureConfigured();
        try {
            if (!ciphertext.startsWith(VERSION_PREFIX)) {
                return ciphertext;
            }
            final byte[] payload = Base64.getDecoder().decode(ciphertext.substring(VERSION_PREFIX.length()));
            if (payload.length <= GCM_IV_LENGTH_BYTES) {
                throw new IllegalArgumentException("invalid encrypted account");
            }
            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, payload, 0,
                    GCM_IV_LENGTH_BYTES));
            return new String(cipher.doFinal(payload, GCM_IV_LENGTH_BYTES,
                    payload.length - GCM_IV_LENGTH_BYTES), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "收款账号解密失败");
        }
    }

    private void ensureConfigured() {
        if (key == null) {
            throw new BusinessException(CommonErrorCode.SYSTEM_ERROR, "提现账号加密密钥未配置");
        }
    }

    private boolean isProduction() {
        return activeProfile != null && activeProfile.toLowerCase().contains("prod");
    }
}
