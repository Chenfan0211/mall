package com.mall.common.security;

public final class AuthHeaderNames {

    public static final String ACCOUNT_ID = "X-Mall-Account-Id";
    public static final String SUBJECT_TYPE = "X-Mall-Subject-Type";
    public static final String SUBJECT_ID = "X-Mall-Subject-Id";
    public static final String USERNAME = "X-Mall-Username";
    public static final String PORTAL_CODE = "X-Mall-Portal-Code";
    public static final String AUTHORITIES = "X-Mall-Authorities";
    public static final String CITY_IDS = "X-Mall-City-Ids";
    public static final String SUPPLIER_IDS = "X-Mall-Supplier-Ids";
    public static final String STATION_IDS = "X-Mall-Station-Ids";
    public static final String WAREHOUSE_IDS = "X-Mall-Warehouse-Ids";
    public static final String DRIVER_IDS = "X-Mall-Driver-Ids";
    public static final String LEADER_IDS = "X-Mall-Leader-Ids";
    public static final String ALL_PLATFORM = "X-Mall-All-Platform";
    public static final String RELAY_SERVICE = "X-Mall-Relay-Service";
    public static final String RELAY_TIMESTAMP = "X-Mall-Relay-Timestamp";
    public static final String RELAY_NONCE = "X-Mall-Relay-Nonce";
    public static final String RELAY_SIGNATURE = "X-Mall-Relay-Signature";
    public static final String RELAY_BODY_SHA256 = "X-Mall-Relay-Body-Sha256";
    public static final String RELAY_PURPOSE = "X-Mall-Relay-Purpose";

    private AuthHeaderNames() {
    }
}
