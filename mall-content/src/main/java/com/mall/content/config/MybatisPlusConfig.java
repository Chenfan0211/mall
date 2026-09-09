package com.mall.content.config;
import com.baomidou.mybatisplus.annotation.DbType; import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor; import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.mall.common.security.MallDataPermissionHandler; import org.springframework.context.annotation.Bean; import org.springframework.context.annotation.Configuration;
@Configuration public class MybatisPlusConfig { @Bean MybatisPlusInterceptor interceptor() { var value = new MybatisPlusInterceptor(); value.addInnerInterceptor(new DataPermissionInterceptor(new MallDataPermissionHandler())); value.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL)); return value; } }
