package com.mall.payment.config;

import com.mall.payment.service.PaymentChannelVerifier;
import com.mall.common.security.RuntimeProfileSafety;
import com.mall.payment.service.DisabledWechatPaymentGateway;
import com.mall.payment.service.WechatPaymentGateway;
import com.mall.payment.service.impl.WechatV3PaymentGateway;
import com.mall.payment.mapper.PayTradeMapper;
import com.mall.payment.service.impl.HmacSha256PaymentChannelVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;

@Configuration
public class PaymentChannelSecurityConfig {

    @Bean
    public PaymentChannelVerifier paymentChannelVerifier(
            @Value("${payment.callback.secret:}") final String secret,
            @Value("${payment.callback.timestamp-tolerance-seconds:300}") final long toleranceSeconds) {
        return new HmacSha256PaymentChannelVerifier(secret, toleranceSeconds);
    }

    @Bean
    public Object paymentProductionSecurityGuard(
            final Environment environment,
            @Value("${payment.callback.test-profile:false}") final boolean testProfile,
            @Value("${payment.callback.require-signature:false}") final boolean requireSignature,
            @Value("${payment.wechat.enabled:false}") final boolean wechatEnabled) {
        validateProductionConfiguration(String.join(",", environment.getActiveProfiles()),
                testProfile, requireSignature, wechatEnabled);
        return new Object();
    }

    static void validateProductionConfiguration(final String activeProfiles, final boolean testProfile,
            final boolean requireSignature, final boolean wechatEnabled) {
        final java.util.Set<String> profiles = java.util.Arrays.stream(
                        (activeProfiles == null ? "" : activeProfiles).split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(java.util.stream.Collectors.toSet());
        RuntimeProfileSafety.requireSingleRuntimeProfile(activeProfiles);
        if (profiles.contains("sandbox") && wechatEnabled) {
            throw new IllegalStateException("Sandbox 环境禁止启用真实微信支付通道");
        }
        if (!profiles.contains("prod")) {
            return;
        }
        if (testProfile) {
            throw new IllegalStateException("生产环境禁止启用模拟支付回调");
        }
        if (!requireSignature) {
            throw new IllegalStateException("生产环境必须启用支付回调验签");
        }
    }

    @Bean
    @Profile("!sandbox")
    @ConditionalOnProperty(name = "payment.wechat.enabled", havingValue = "false", matchIfMissing = true)
    @ConditionalOnMissingBean(WechatPaymentGateway.class)
    public WechatPaymentGateway disabledWechatPaymentGateway(
            @Value("${spring.profiles.active:}") final String activeProfiles) {
        return new DisabledWechatPaymentGateway();
    }

    @Bean
    @Profile("!sandbox")
    @ConditionalOnProperty(name = "payment.wechat.enabled", havingValue = "true")
    public WechatPaymentGateway wechatV3PaymentGateway(
            @Value("${payment.wechat.app-id:}") final String appId,
            @Value("${payment.wechat.mch-id:}") final String merchantId,
            @Value("${payment.wechat.merchant-serial-number:}") final String merchantSerialNumber,
            @Value("${payment.wechat.private-key-path:}") final String privateKeyPath,
            @Value("${payment.wechat.api-v3-key:}") final String apiV3Key,
            @Value("${payment.wechat.notify-url:}") final String notifyUrl,
            final PayTradeMapper payTradeMapper) {
        if (appId.isBlank() || merchantId.isBlank() || merchantSerialNumber.isBlank()
                || privateKeyPath.isBlank() || apiV3Key.isBlank() || notifyUrl.isBlank()) {
            throw new IllegalStateException("微信支付已启用，但商户号、证书、API v3 Key 或通知地址未完整配置");
        }
        return new WechatV3PaymentGateway(appId, merchantId, merchantSerialNumber, privateKeyPath,
                apiV3Key, notifyUrl, payTradeMapper);
    }
}
