package com.mall.common.security;

import java.time.Duration;
import org.springframework.util.StringUtils;

public final class InternalServiceNonceReplayGuard {

    private final Duration maxSkew;
    private final long maxSkewMillis;
    private final InternalServiceNonceStore store;

    public InternalServiceNonceReplayGuard(final Duration maxSkew, final InternalServiceNonceStore store) {
        this.maxSkew = maxSkew;
        this.maxSkewMillis = maxSkew.toMillis();
        this.store = store;
    }

    public boolean accept(final String service, final String nonce, final long timestamp, final long now) {
        if (!StringUtils.hasText(service) || !StringUtils.hasText(nonce) || isOutsideWindow(timestamp, now)) {
            return false;
        }
        return store.claim(service + ':' + nonce, maxSkew);
    }

    private boolean isOutsideWindow(final long timestamp, final long now) {
        if (timestamp > now) {
            return true;
        }
        try {
            final long difference = Math.subtractExact(now, timestamp);
            return difference > maxSkewMillis;
        } catch (final ArithmeticException ex) {
            return true;
        }
    }
}
