package com.xiaozhi.web.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Python AI 服务客户端配置
 * 从 application.yml 读取 ai.service.* 配置
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "ai.service")
public class AiClientConfig {

    /** Python AI 服务基础URL */
    private String url = "http://localhost:8000";

    /** 连接超时（毫秒） */
    private int connectTimeout = 5000;

    /** 读取超时（毫秒） */
    private int readTimeout = 120000;
}
