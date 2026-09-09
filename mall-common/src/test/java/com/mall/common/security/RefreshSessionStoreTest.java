package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RefreshSessionStoreTest {

    @Test
    void refreshSession_isSingleUseAndCanBeRevoked() {
        final InMemoryRevocationStore store = new InMemoryRevocationStore();
        store.registerSession("session-1", "jti-1", 60);

        assertTrue(store.isSessionActive("session-1", "jti-1"));
        assertTrue(store.rotateSession("session-1", "jti-1", "jti-2", 60));
        assertFalse(store.isSessionActive("session-1", "jti-1"));
        assertTrue(store.isSessionActive("session-1", "jti-2"));
        assertFalse(store.rotateSession("session-1", "jti-1", "jti-3", 60));

        store.revokeSession("session-1", 60);
        assertFalse(store.isSessionActive("session-1", "jti-2"));
    }
}
