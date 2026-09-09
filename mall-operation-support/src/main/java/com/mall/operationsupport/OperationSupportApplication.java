package com.mall.operationsupport;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceCommandAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.common.security.RedisNonceStore;
import com.mall.common.security.MallDataPermissionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.context.annotation.Import;
import com.mall.system.service.impl.OperationAuditServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.mall.operation", "com.mall.report", "com.mall.notify", "com.mall.job", "com.mall.common"},
        nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class,
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = SpringBootApplication.class),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "com\\.mall\\.(operation|report|notify|job)\\.config\\.(SecurityConfig|MybatisConfig|MybatisPlusConfig|OutboxConfig)")
        })
@MapperScan({"com.mall.operation.mapper", "com.mall.report.mapper", "com.mall.notify.mapper", "com.mall.job.mapper",
        "com.mall.common.event", "com.mall.operation.mq", "com.mall.system.mapper"})
@EnableMethodSecurity
@Import(OperationAuditServiceImpl.class)
public class OperationSupportApplication {

    public static void main(final String[] args) {
        SpringApplication.run(OperationSupportApplication.class, args);
    }

    @Bean
    public Object operationEventRuntimeGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${mall.event.rocketmq.enabled:false}") final boolean rocketMqEnabled) {
        if (activeProfiles.contains("prod") && !rocketMqEnabled) {
            throw new IllegalStateException("生产 OperationSupport 必须启用 RocketMQ，禁止静默跳过事件投递");
        }
        return new Object();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment,
            final InternalServiceNonceReplayGuard replayGuard,
            @Value("${mall.internal-auth.caller-secrets.mall-station:}") final String stationSecret) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new InternalServiceCommandAuthenticationFilter(List.of(
                        new InternalServiceCommandAuthenticationFilter.Policy("POST",
                                "^/api/operation/exceptions/station-reports$", "mall-station", "operation.exception.report")),
                        Map.of("mall-station", stationSecret), replayGuard), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new GatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public InternalServiceNonceReplayGuard internalServiceNonceReplayGuard(
            final StringRedisTemplate redisTemplate) {
        return new InternalServiceNonceReplayGuard(Duration.ofMinutes(5), new RedisNonceStore(redisTemplate));
    }

    @Bean
    @ConditionalOnProperty(name = "mall.event.rocketmq.enabled", havingValue = "false", matchIfMissing = true)
    public OutboxPublisher outboxPublisher(final OutboxEventMapper mapper, final ObjectMapper objectMapper,
            @Value("${spring.application.name}") final String serviceName) {
        return new OutboxPublisher(serviceName, mapper, event -> {
            throw new IllegalStateException("Outbox writer does not publish directly");
        }, objectMapper);
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        final MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new DataPermissionInterceptor(new MallDataPermissionHandler()));
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
