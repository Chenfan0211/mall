package com.mall.auth.integration;

public interface WechatCode2SessionClient {
    WechatCode2SessionResult exchange(String appId, String appSecret, String code);
}
