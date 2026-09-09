package com.mall.common.security;

import java.time.Duration;

@FunctionalInterface
public interface InternalServiceNonceStore {

    boolean claim(String key, Duration ttl);
}
