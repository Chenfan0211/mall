package com.mall.report;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
@SpringBootApplication(scanBasePackages = {"com.mall.report", "com.mall.common"})
public class ReportApplication { public static void main(final String[] args) { SpringApplication.run(ReportApplication.class, args); } }
