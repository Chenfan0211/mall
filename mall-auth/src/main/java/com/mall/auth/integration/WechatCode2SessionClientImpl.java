package com.mall.auth.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.auth.config.WechatLoginConfig;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;

/** 微信 code2Session 调用边界。敏感响应只在内存中短暂存在。 */
@Component
public class WechatCode2SessionClientImpl implements WechatCode2SessionClient {
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String endpoint;

    public WechatCode2SessionClientImpl(final ObjectMapper objectMapper, final HttpClient httpClient,
            final String endpoint) {
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
        this.endpoint = endpoint;
    }

    @Autowired
    public WechatCode2SessionClientImpl(final ObjectMapper objectMapper, final HttpClient httpClient,
            final WechatLoginConfig.Properties properties) {
        this(objectMapper, httpClient, properties.getCode2SessionEndpoint());
    }

    @Override
    public WechatCode2SessionResult exchange(final String appId, final String appSecret, final String code) {
        if (!StringUtils.hasText(appId) || !StringUtils.hasText(appSecret) || !StringUtils.hasText(code)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "微信登录凭证参数无效");
        }
        final String query = "appid=" + encode(appId) + "&secret=" + encode(appSecret)
                + "&js_code=" + encode(code) + "&grant_type=authorization_code";
        try {
            final HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint + "?" + query))
                    .header("Accept", "application/json")
                    .GET().build();
            final HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信登录凭证校验失败");
            }
            return parseResponse(response.body());
        } catch (IOException | InterruptedException | IllegalArgumentException exception) {
            if (exception instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信登录服务暂不可用");
        }
    }

    public WechatCode2SessionResult parseResponse(final String body) {
        try {
            final JsonNode root = objectMapper.readTree(body);
            if (root == null || root.hasNonNull("errcode") && root.get("errcode").asInt() != 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信登录凭证校验失败");
            }
            final String openId = text(root, "openid");
            final String sessionKey = text(root, "session_key");
            if (!StringUtils.hasText(openId) || !StringUtils.hasText(sessionKey)) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信登录凭证校验失败");
            }
            return new WechatCode2SessionResult(openId, sessionKey, text(root, "unionid"));
        } catch (IOException | IllegalArgumentException exception) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信登录凭证校验失败");
        }
    }

    private String text(final JsonNode node, final String field) {
        final JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private String encode(final String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
