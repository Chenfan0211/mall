package com.mall.finance.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WithdrawAccountCipherTest {

    @Test
    void encryptsAccountAtRestAndDecryptsOnlyWithConfiguredKey() {
        final WithdrawAccountCipher cipher = configuredCipher("test");

        final String encrypted = cipher.encrypt("622200000001");

        assertNotEquals("622200000001", encrypted);
        assertEquals("622200000001", cipher.decrypt(encrypted));
    }

    @Test
    void productionWithoutKeyFailsFast() {
        final WithdrawAccountCipher cipher = new WithdrawAccountCipher();
        ReflectionTestUtils.setField(cipher, "activeProfile", "prod");

        assertThrows(IllegalStateException.class, cipher::initialize);
    }

    private WithdrawAccountCipher configuredCipher(final String profile) {
        final WithdrawAccountCipher cipher = new WithdrawAccountCipher();
        ReflectionTestUtils.setField(cipher, "activeProfile", profile);
        ReflectionTestUtils.setField(cipher, "base64Key", Base64.getEncoder().encodeToString(new byte[32]));
        cipher.initialize();
        return cipher;
    }
}
