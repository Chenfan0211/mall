package com.mall.common.security;

public final class InternalServiceAuthHeaders {

    public static final String SERVICE = "X-Mall-Internal-Service";
    public static final String PURPOSE = "X-Mall-Internal-Purpose";
    public static final String TIMESTAMP = "X-Mall-Internal-Timestamp";
    public static final String NONCE = "X-Mall-Internal-Nonce";
    public static final String SIGNATURE = "X-Mall-Internal-Signature";

    private InternalServiceAuthHeaders() {
    }
}
