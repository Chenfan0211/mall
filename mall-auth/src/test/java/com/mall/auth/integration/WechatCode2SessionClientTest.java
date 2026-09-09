package com.mall.auth.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.exception.BusinessException;
import java.net.http.HttpClient;
import org.junit.jupiter.api.Test;

class WechatCode2SessionClientTest {

    @Test
    void responseErrorDoesNotExposeSessionSecrets() {
        final WechatCode2SessionClientImpl client = new WechatCode2SessionClientImpl(
                new ObjectMapper(), HttpClient.newHttpClient(), "https://example.invalid");

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> client.parseResponse("{\"errcode\":40013,\"errmsg\":\"bad appid\",\"session_key\":\"secret\"}"));

        assertEquals("微信登录凭证校验失败", exception.getMessage());
    }

    @Test
    void parsesSuccessfulResponse() {
        final WechatCode2SessionClientImpl client = new WechatCode2SessionClientImpl(
                new ObjectMapper(), HttpClient.newHttpClient(), "https://example.invalid");

        final WechatCode2SessionResult result = client.parseResponse(
                "{\"openid\":\"open\",\"session_key\":\"secret\",\"unionid\":\"union\"}");

        assertEquals("open", result.openId());
        assertEquals("secret", result.sessionKey());
        assertEquals("union", result.unionId());
    }
}
