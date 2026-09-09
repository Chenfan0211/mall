package com.mall.operation.config;

import com.mall.common.security.GatewayAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import java.util.List;
import java.util.Map;
import com.mall.common.security.InternalServiceCommandAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.RedisNonceStore;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public InternalServiceNonceReplayGuard internalServiceNonceReplayGuard(
            final StringRedisTemplate redisTemplate) {
        return new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), new RedisNonceStore(redisTemplate));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment,
            final InternalServiceNonceReplayGuard replayGuard,
            @Value("${mall.internal-auth.caller-secrets.mall-station:}") final String stationSecret) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new InternalServiceCommandAuthenticationFilter(List.of(
                        new InternalServiceCommandAuthenticationFilter.Policy("POST", "^/api/operation/exceptions/station-reports$",
                                "mall-station", "operation.exception.report")),
                        Map.of("mall-station", stationSecret), replayGuard), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new GatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry.anyRequest().authenticated());
        return http.build();
    }
}
