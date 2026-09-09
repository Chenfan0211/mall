package com.mall.aftersale.config;

import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.data.redis.core.StringRedisTemplate;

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
            @Value("${mall.internal-auth.caller-secrets.mall-operation-support:}") final String secret,
            final InternalServiceNonceReplayGuard replayGuard) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new InternalAfterSaleCommandAuthenticationFilter(secret, replayGuard),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new GatewayAuthenticationFilter(environment),
                        InternalAfterSaleCommandAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry.anyRequest().authenticated());
        return http.build();
    }
}
