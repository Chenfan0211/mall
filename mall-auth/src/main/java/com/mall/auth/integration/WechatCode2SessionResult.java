package com.mall.auth.integration;

public record WechatCode2SessionResult(String openId, String sessionKey, String unionId) {
}
