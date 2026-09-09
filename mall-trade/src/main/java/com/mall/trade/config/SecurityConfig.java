package com.mall.trade.config;

import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import java.time.Duration;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.mall.common.security.InternalServiceCommandAuthenticationFilter;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public InternalServiceNonceReplayGuard internalServiceNonceReplayGuard(
            final StringRedisTemplate redisTemplate) {
        return new InternalServiceNonceReplayGuard(Duration.ofMinutes(5),
                new RedisInternalServiceNonceStore(redisTemplate));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment,
            @Value("${mall.internal-auth.caller-secrets.mall-user:}") final String mallUserSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-operation-support:}")
            final String operationSupportSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-station:}") final String stationSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-payment:}") final String paymentSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-job:}") final String jobSecret,
            final InternalServiceNonceReplayGuard replayGuard) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new InternalTradeCommandAuthenticationFilter(Map.of(
                                "mall-user", mallUserSecret,
                                "mall-operation-support", operationSupportSecret), replayGuard),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new InternalServiceCommandAuthenticationFilter(List.of(
                        new InternalServiceCommandAuthenticationFilter.Policy("POST", "^/api/trade/orders/delivery-confirm$",
                                "mall-station", "trade.order.delivery-confirm"),
                        new InternalServiceCommandAuthenticationFilter.Policy("POST", "^/api/trade/[^/]+/mark-paid$",
                                "mall-payment", "trade.order.mark-paid"),
                        new InternalServiceCommandAuthenticationFilter.Policy("POST", "^/api/trade/[^/]+/internal/timeout-close$",
                                "mall-job", "trade.order.timeout-close"),
                        new InternalServiceCommandAuthenticationFilter.Policy("POST", "^/api/trade/[^/]+/internal/inventory-release/retry$",
                                "mall-job", "trade.order.inventory-release-retry"),
                        new InternalServiceCommandAuthenticationFilter.Policy("POST", "^/api/trade/[^/]+/internal/inventory-sale/retry$",
                                "mall-job", "trade.order.inventory-sale-retry")),
                        Map.of("mall-station", stationSecret, "mall-payment", paymentSecret, "mall-job", jobSecret), replayGuard),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new GatewayAuthenticationFilter(environment),
                        InternalTradeCommandAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry.anyRequest().authenticated());
        return http.build();
    }
}
