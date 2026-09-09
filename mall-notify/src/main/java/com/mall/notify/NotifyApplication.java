package com.mall.notify;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication(scanBasePackages = {"com.mall.notify", "com.mall.common"})
public class NotifyApplication { public static void main(final String[] args) { SpringApplication.run(NotifyApplication.class, args); } }
