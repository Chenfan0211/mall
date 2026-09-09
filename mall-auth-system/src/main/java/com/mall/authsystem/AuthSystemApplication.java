package com.mall.authsystem;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.LoginTokenCodec;
import com.mall.common.security.InMemoryRevocationStore;
import com.mall.common.security.RedisRevocationStore;
import com.mall.common.security.RevocationStore;
import com.mall.common.security.MallDataPermissionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.mall.auth", "com.mall.system", "com.mall.common"},
        nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class,
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = SpringBootApplication.class),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "com\\.mall\\.(auth|system)\\.config\\.(AuthSecurityConfig|SecurityConfig|MybatisConfig|MybatisPlusConfig)")
        })
@MapperScan({"com.mall.auth.mapper", "com.mall.system.mapper"})
@EnableMethodSecurity
public class AuthSystemApplication {

    public static void main(final String[] args) {
        SpringApplication.run(AuthSystemApplication.class, args);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public LoginTokenCodec loginTokenCodec(
            final ObjectMapper objectMapper,
            @Value("${mall.security.access-token-secret:${mall.security.token-secret}}") final String accessTokenSecret,
            @Value("${mall.security.refresh-token-secret:${mall.security.token-secret}}") final String refreshTokenSecret,
            @Value("${mall.security.token-issuer:mall-production}") final String tokenIssuer,
            @Value("${mall.security.environment-mode:PROD}") final String environmentMode,
            @Value("${mall.security.session-prefix:prod:}") final String sessionPrefix,
            final Environment environment,
            final RevocationStore revocationStore) {
        if (environment.acceptsProfiles(Profiles.of("prod", "sandbox"))
                && accessTokenSecret.equals(refreshTokenSecret)) {
            throw new IllegalStateException("生产或 Sandbox 环境必须使用相互独立的 Access/Refresh Token 密钥");
        }
        return new LoginTokenCodec(objectMapper, accessTokenSecret, refreshTokenSecret, revocationStore,
                tokenIssuer, environmentMode, sessionPrefix);
    }

    @Bean
    public RevocationStore revocationStore(final ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            final Environment environment) {
        final StringRedisTemplate template = redisTemplateProvider.getIfAvailable();
        final boolean redisRequired = environment.acceptsProfiles(Profiles.of("prod", "sandbox"));
        if (template == null && redisRequired) {
            throw new IllegalStateException("生产或 Sandbox 环境必须配置 Redis 会话存储");
        }
        if (template != null && redisRequired) {
            try {
                if (template.getConnectionFactory() == null) {
                    throw new IllegalStateException("生产或 Sandbox 环境 Redis 会话存储不可用");
                }
                try (org.springframework.data.redis.connection.RedisConnection connection =
                        template.getConnectionFactory().getConnection()) {
                    if (!"PONG".equalsIgnoreCase(connection.ping())) {
                        throw new IllegalStateException("生产或 Sandbox 环境 Redis 会话存储不可用");
                    }
                }
            } catch (RuntimeException exception) {
                throw new IllegalStateException("生产或 Sandbox 环境 Redis 会话存储不可用", exception);
            }
        }
        return template == null ? new InMemoryRevocationStore() : new RedisRevocationStore(template);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http, final Environment environment) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(gatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers("/api/auth/password-login",
                                "/api/auth/refresh",
                                "/api/auth/token/refresh",
                                "/api/auth/wechat-login",
                                "/api/auth/wechat-mini-program/login",
                                "/actuator/health", "/error").permitAll()
                        .anyRequest().authenticated());
        return http.build();
    }

    GatewayAuthenticationFilter gatewayAuthenticationFilter(final Environment environment) {
        return new GatewayAuthenticationFilter(environment);
    }

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        final MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new DataPermissionInterceptor(new MallDataPermissionHandler()));
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
