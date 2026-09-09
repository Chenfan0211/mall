package com.mall.auth.config;

import java.net.http.HttpClient;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration
@EnableConfigurationProperties({WechatLoginConfig.Properties.class, SandboxWechatLoginProperties.class})
public class WechatLoginConfig {
    @Bean
    public HttpClient wechatHttpClient() {
        return HttpClient.newBuilder().build();
    }

    @ConfigurationProperties(prefix = "mall.wechat.mini-program")
    public static class Properties {
        private String appId;
        private String appSecret;
        private String code2SessionEndpoint = "https://api.weixin.qq.com/sns/jscode2session";
        private String portalCode = "user-h5";

        public String getAppId() { return appId; }
        public void setAppId(final String appId) { this.appId = appId; }
        public String getAppSecret() { return appSecret; }
        public void setAppSecret(final String appSecret) { this.appSecret = appSecret; }
        public String getCode2SessionEndpoint() { return code2SessionEndpoint; }
        public void setCode2SessionEndpoint(final String endpoint) { this.code2SessionEndpoint = endpoint; }
        public String getPortalCode() { return portalCode; }
        public void setPortalCode(final String portalCode) { this.portalCode = portalCode; }
        public boolean configured() { return StringUtils.hasText(appId) && StringUtils.hasText(appSecret); }
    }
}
