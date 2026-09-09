package com.mall.common.security;

public interface RevocationStore {

    void revoke(String jti, long ttlSeconds);

    boolean isRevoked(String jti);

    default void registerSession(final String sessionId, final String refreshJti, final long ttlSeconds) {
    }

    default boolean isSessionActive(final String sessionId, final String refreshJti) {
        return true;
    }

    default boolean rotateSession(final String sessionId, final String oldRefreshJti,
            final String newRefreshJti, final long ttlSeconds) {
        return true;
    }

    default void revokeSession(final String sessionId, final long ttlSeconds) {
    }
}
