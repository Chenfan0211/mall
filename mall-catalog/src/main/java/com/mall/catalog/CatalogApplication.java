package com.mall.catalog;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.mall.common.security.GatewayAuthenticationFilter;
import com.mall.common.security.MallDataPermissionHandler;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@SpringBootApplication
@ComponentScan(
        basePackages = {"com.mall.product", "com.mall.sale", "com.mall.content", "com.mall.common"},
        nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class,
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = SpringBootApplication.class),
                @ComponentScan.Filter(
                        type = FilterType.REGEX,
                        pattern = "com\\.mall\\.(product|sale|content)\\.config\\.(SecurityConfig|MybatisConfig|MybatisPlusConfig)")
        })
@MapperScan({"com.mall.product.mapper", "com.mall.sale.mapper", "com.mall.content.mapper"})
@EnableMethodSecurity
public class CatalogApplication {

    public static void main(final String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(final HttpSecurity http,
            final org.springframework.core.env.Environment environment) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .addFilterBefore(new GatewayAuthenticationFilter(environment), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(registry -> registry
                        .requestMatchers("/actuator/health", "/error").permitAll()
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
