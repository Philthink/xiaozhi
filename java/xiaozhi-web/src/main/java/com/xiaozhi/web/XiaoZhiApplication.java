package com.xiaozhi.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 小智办公助手 - Spring Boot 启动类
 */
@EnableAsync
@SpringBootApplication
public class XiaoZhiApplication {

    public static void main(String[] args) {
        SpringApplication.run(XiaoZhiApplication.class, args);
        System.out.println("==========================================");
        System.out.println("  小智办公助手启动成功!");
        System.out.println("  Swagger: http://localhost:8080/doc.html");
        System.out.println("==========================================");
    }
}
