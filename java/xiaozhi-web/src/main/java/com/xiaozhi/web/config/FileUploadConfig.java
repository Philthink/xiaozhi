package com.xiaozhi.web.config;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件上传配置
 * 从 application.yml 读取 file.upload.* 配置
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "file.upload")
public class FileUploadConfig {

    /** 文件存储根路径 */
    private String path = "~/Downloads/workspace/files";

    /**
     * 初始化：确保存储目录存在
     */
    @PostConstruct
    public void init() {
        try {
            Path uploadPath = Paths.get(path);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
        } catch (Exception e) {
            throw new RuntimeException("文件存储目录创建失败: " + path, e);
        }
    }
}
