package com.mall.user.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;

@Configuration
@EnableConfigurationProperties(WechatPhoneConfig.Properties.class)
public class WechatPhoneConfig {

    @Bean
    public HttpClient wechatPhoneHttpClient() {
        return HttpClient.newBuilder().build();
    }

    @ConfigurationProperties(prefix = "mall.wechat.mini-program")
    public static class Properties {
        private String appId;
        private String appSecret;
        private String accessTokenEndpoint = "https://api.weixin.qq.com/cgi-bin/token";
        private String phoneEndpoint = "https://api.weixin.qq.com/wxa/business/getuserphonenumber";

        public String getAppId() { return appId; }
        public void setAppId(final String appId) { this.appId = appId; }
        public String getAppSecret() { return appSecret; }
        public void setAppSecret(final String appSecret) { this.appSecret = appSecret; }
        public String getAccessTokenEndpoint() { return accessTokenEndpoint; }
        public void setAccessTokenEndpoint(final String value) { this.accessTokenEndpoint = value; }
        public String getPhoneEndpoint() { return phoneEndpoint; }
        public void setPhoneEndpoint(final String value) { this.phoneEndpoint = value; }
    }
}
