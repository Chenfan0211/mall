package com.mall.common.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class InternalServiceNonceReplayGuardTest {

    @Test
    void accept_rejectsOverflowingTimestampAndReplayAcrossInstances() {
        final Set<String> claimed = ConcurrentHashMap.newKeySet();
        final InternalServiceNonceStore sharedStore = (key, ttl) -> claimed.add(key);
        final InternalServiceNonceReplayGuard first =
                new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), sharedStore);
        final InternalServiceNonceReplayGuard second =
                new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), sharedStore);

        assertFalse(first.accept("mall-user", "overflow", Long.MIN_VALUE, 0L));
        assertTrue(first.accept("mall-user", "fresh", 1_000L, 1_000L));
        assertFalse(second.accept("mall-user", "fresh", 1_000L, 1_000L));
    }

    @Test
    void accept_rejectsAnyFutureTimestampBeforeClaimingNonce() {
        final Set<String> claimed = ConcurrentHashMap.newKeySet();
        final InternalServiceNonceStore store = (key, ttl) -> claimed.add(key);
        final InternalServiceNonceReplayGuard guard =
                new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), store);

        assertFalse(guard.accept("mall-user", "future", 1_001L, 1_000L));
        assertTrue(claimed.isEmpty());
    }
}
