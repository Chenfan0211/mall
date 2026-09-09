package com.mall.payment.config;

import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceCommandAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.RedisNonceStore;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    public InternalServiceNonceReplayGuard internalServiceNonceReplayGuard(
            final StringRedisTemplate redisTemplate) {
        return new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), new RedisNonceStore(redisTemplate));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment,
            @Value("${mall.internal-auth.caller-secrets.mall-job:}") final String mallJobSecret,
            final ObjectProvider<InternalServiceNonceReplayGuard> replayGuardProvider) throws Exception {
        final InternalServiceNonceReplayGuard replayGuard = replayGuardProvider.getIfAvailable();
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new GatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers("/api/payment/wechat/transactions/notify",
                                "/api/payment/wechat/refunds/notify").permitAll()
                        .anyRequest().authenticated());
        if (replayGuard != null) {
            http.addFilterBefore(new InternalServiceCommandAuthenticationFilter(List.of(
                    new InternalServiceCommandAuthenticationFilter.Policy("POST",
                            "^/api/payment/trades/[^/]+/internal/cancel$", "mall-job",
                            "payment.trade.cancel"),
                    new InternalServiceCommandAuthenticationFilter.Policy("POST",
                            "^/api/payment/trades/[^/]+/internal/reconcile$", "mall-job",
                            "payment.trade.reconcile"),
                    new InternalServiceCommandAuthenticationFilter.Policy("POST",
                            "^/api/payment/refunds/internal/recover$", "mall-job",
                            "payment.refund.recover")),
                    Map.of("mall-job", mallJobSecret), replayGuard), UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }
}
