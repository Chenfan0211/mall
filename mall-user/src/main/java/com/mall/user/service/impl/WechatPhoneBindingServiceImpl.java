package com.mall.user.service.impl;

import com.mall.common.exception.BusinessException;
import com.mall.common.result.CommonErrorCode;
import com.mall.user.config.WechatPhoneConfig;
import com.mall.user.entity.UsrUser;
import com.mall.user.mapper.UsrUserMapper;
import com.mall.user.service.WechatPhoneBindingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** 生产环境微信手机号绑定。动态 code 只用于向微信换取手机号，不落库、不写日志。 */
@Service
@Profile("prod")
public class WechatPhoneBindingServiceImpl implements WechatPhoneBindingService {
    private final UsrUserMapper userMapper;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final WechatPhoneConfig.Properties properties;

    public WechatPhoneBindingServiceImpl(final UsrUserMapper userMapper,
            final HttpClient wechatPhoneHttpClient,
            final ObjectMapper objectMapper,
            final WechatPhoneConfig.Properties properties) {
        this.userMapper = userMapper;
        this.httpClient = wechatPhoneHttpClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    @Transactional
    public String bind(final Long userId, final String code) {
        if (userId == null || !StringUtils.hasText(code)) {
            throw new BusinessException(CommonErrorCode.PARAM_ERROR, "用户和微信手机号code不能为空");
        }
        if (!StringUtils.hasText(properties.getAppId()) || !StringUtils.hasText(properties.getAppSecret())) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信手机号绑定渠道未配置");
        }
        final UsrUser user = userMapper.selectById(userId);
        if (user == null || !Long.valueOf(1L).equals(user.getStatus())) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND, "用户不存在或已禁用");
        }
        final String accessToken = requestAccessToken();
        final String phone = requestPhone(accessToken, code);
        user.setMobile(phone);
        userMapper.updateById(user);
        return phone;
    }

    private String requestAccessToken() {
        final String endpoint = properties.getAccessTokenEndpoint()
                + "?grant_type=client_credential&appid=" + urlEncode(properties.getAppId())
                + "&secret=" + urlEncode(properties.getAppSecret());
        final JsonNode body = send(HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(Duration.ofSeconds(5)).GET().build());
        if (body.path("errcode").asInt(0) != 0 || !StringUtils.hasText(body.path("access_token").asText(null))) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信访问凭证获取失败");
        }
        return body.path("access_token").asText();
    }

    private String requestPhone(final String accessToken, final String code) {
        try {
            final String json = objectMapper.writeValueAsString(Map.of("code", code));
            final JsonNode body = send(HttpRequest.newBuilder(URI.create(properties.getPhoneEndpoint()
                            + "?access_token=" + urlEncode(accessToken)))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json)).build());
            if (body.path("errcode").asInt(0) != 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信手机号校验失败");
            }
            final String phone = body.path("phone_info").path("purePhoneNumber").asText(null);
            if (!StringUtils.hasText(phone) || !phone.matches("^1\\d{10}$")) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信未返回有效手机号");
            }
            return phone;
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信手机号服务暂时不可用");
        }
    }

    private JsonNode send(final HttpRequest request) {
        try {
            final HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(CommonErrorCode.CONFLICT, "微信服务请求失败");
            }
            return objectMapper.readTree(response.body());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(CommonErrorCode.CONFLICT, "微信服务暂时不可用");
        }
    }

    private String urlEncode(final String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }
}
