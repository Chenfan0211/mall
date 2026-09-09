package com.mall.common.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryRevocationStore implements RevocationStore {

    private final Map<String, Long> revoked = new ConcurrentHashMap<>();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    @Override
    public void revoke(final String jti, final long ttlSeconds) {
        if (jti != null && !jti.isBlank() && ttlSeconds > 0) {
            revoked.put(jti, System.currentTimeMillis() + ttlSeconds * 1000L);
        }
    }

    @Override
    public boolean isRevoked(final String jti) {
        final Long expiresAt = revoked.get(jti);
        if (expiresAt == null) {
            return false;
        }
        if (expiresAt <= System.currentTimeMillis()) {
            revoked.remove(jti, expiresAt);
            return false;
        }
        return true;
    }

    @Override
    public void registerSession(final String sessionId, final String refreshJti, final long ttlSeconds) {
        if (sessionId != null && refreshJti != null && ttlSeconds > 0) {
            sessions.put(sessionId, new Session(refreshJti, System.currentTimeMillis() + ttlSeconds * 1000L));
        }
    }

    @Override
    public synchronized boolean isSessionActive(final String sessionId, final String refreshJti) {
        final Session session = sessions.get(sessionId);
        if (session == null) {
            return false;
        }
        if (session.expiresAt <= System.currentTimeMillis()) {
            sessions.remove(sessionId, session);
            return false;
        }
        return session.refreshJti.equals(refreshJti);
    }

    @Override
    public synchronized boolean rotateSession(final String sessionId, final String oldRefreshJti,
            final String newRefreshJti, final long ttlSeconds) {
        if (!isSessionActive(sessionId, oldRefreshJti)) {
            return false;
        }
        registerSession(sessionId, newRefreshJti, ttlSeconds);
        return true;
    }

    @Override
    public void revokeSession(final String sessionId, final long ttlSeconds) {
        if (sessionId != null) {
            sessions.remove(sessionId);
        }
    }

    private record Session(String refreshJti, long expiresAt) {
    }
}
