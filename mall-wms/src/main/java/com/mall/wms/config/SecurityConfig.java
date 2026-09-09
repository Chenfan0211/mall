package com.mall.wms.config;

import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.PortalAuthorization;
import com.mall.common.security.InternalServiceCommandAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.RedisNonceStore;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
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
    public PortalAuthorization portalAuthorization() {
        return new PortalAuthorization();
    }

    @Bean
    public InternalServiceNonceReplayGuard internalServiceNonceReplayGuard(
            final StringRedisTemplate redisTemplate) {
        return new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), new RedisNonceStore(redisTemplate));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment,
            @Value("${mall.internal-auth.caller-secrets.mall-user:}") final String mallUserSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-trade:}") final String mallTradeSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-payment:}") final String mallPaymentSecret,
            @Value("${mall.internal-auth.caller-secrets.mall-job:}") final String mallJobSecret,
            final InternalServiceNonceReplayGuard replayGuard) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new InternalServiceCommandAuthenticationFilter(List.of(
                        policy("POST", "^/api/wms/inventory/locks$", "mall-user", "wms.inventory.lock"),
                        policy("POST", "^/api/wms/inventory/locks/[^/]+/release$", "mall-user", "wms.inventory.release"),
                        policy("POST", "^/api/wms/inventory/locks/[^/]+/release$", "mall-trade", "wms.inventory.release"),
                        policy("POST", "^/api/wms/inventory/locks/[^/]+/release$", "mall-payment", "wms.inventory.release"),
                        policy("POST", "^/api/wms/inventory/locks/[^/]+/release$", "mall-job", "wms.inventory.release"),
                        policy("POST", "^/api/wms/inventory/locks/orphans/release$", "mall-job", "wms.inventory.release"),
                        policy("POST", "^/api/wms/inventory/locks/[^/]+/confirm-sold$", "mall-user", "wms.inventory.confirm-sold"),
                        policy("POST", "^/api/wms/inventory/locks/[^/]+/confirm-sold$", "mall-trade", "wms.inventory.confirm-sold")),
                        Map.of("mall-user", mallUserSecret, "mall-trade", mallTradeSecret,
                                "mall-payment", mallPaymentSecret, "mall-job", mallJobSecret), replayGuard),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new GatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry.anyRequest().authenticated());
        return http.build();
    }

    private static InternalServiceCommandAuthenticationFilter.Policy policy(final String method,
            final String path, final String service, final String purpose) {
        return new InternalServiceCommandAuthenticationFilter.Policy(method, path, service, purpose);
    }
}
