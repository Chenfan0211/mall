package com.mall.settlement;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.InternalServiceNonceReplayGuard;
import com.mall.aftersale.config.InternalAfterSaleCommandAuthenticationFilter;
import com.mall.aftersale.config.RedisInternalServiceNonceStore;
import com.mall.common.security.MallDataPermissionHandler;
import com.mall.common.security.PortalAuthorization;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.event.OutboxEventMapper;
import com.mall.common.event.OutboxPublisher;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.mall.payment", "com.mall.aftersale", "com.mall.finance", "com.mall.supplier", "com.mall.wms", "com.mall.common"},
        nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class,
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = SpringBootApplication.class),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "com\\.mall\\.(payment|aftersale|finance|supplier|wms)\\.config\\.(SecurityConfig|MybatisConfig|MybatisPlusConfig|SupplierEventRuntimeConfiguration)")
        })
@MapperScan({"com.mall.payment.mapper", "com.mall.aftersale.mapper", "com.mall.finance.mapper",
        "com.mall.supplier.mapper", "com.mall.wms.mapper", "com.mall.common.event"})
@EnableMethodSecurity
public class SettlementApplication {

    public static void main(final String[] args) {
        SpringApplication.run(SettlementApplication.class, args);
    }

    @Bean
    public PortalAuthorization portalAuthorization() {
        return new PortalAuthorization();
    }

    /** 生产聚合服务必须保持 Outbox 可发布；微信支付可显式关闭。 */
    @Bean
    public Object settlementProductionRuntimeGuard(
            @Value("${spring.profiles.active:}") final String activeProfiles,
            @Value("${mall.event.rocketmq.enabled:false}") final boolean rocketMqEnabled,
            @Value("${payment.wechat.enabled:false}") final boolean wechatEnabled) {
        if (activeProfiles.contains("prod") && !rocketMqEnabled) {
            throw new IllegalStateException("生产 Settlement 必须启用 RocketMQ，禁止以 Outbox 占位传输器启动");
        }
        return new Object();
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
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers("/api/payment/wechat/transactions/notify",
                                "/api/payment/wechat/refunds/notify", "/actuator/health", "/error").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        final MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new DataPermissionInterceptor(new MallDataPermissionHandler()));
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
