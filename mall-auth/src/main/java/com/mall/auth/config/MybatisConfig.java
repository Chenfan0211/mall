package com.mall.auth.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan({"com.mall.system.mapper", "com.mall.auth.mapper"})
public class MybatisConfig {
}
