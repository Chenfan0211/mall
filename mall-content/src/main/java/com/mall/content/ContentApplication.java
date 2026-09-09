package com.mall.content;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication(scanBasePackages = {"com.mall.content", "com.mall.common"})
public class ContentApplication { public static void main(final String[] args) { SpringApplication.run(ContentApplication.class, args); } }
