package com.xiaozhi.common.constant;

import java.util.Set;

/**
 * 文件上传相关常量
 */
public interface FileConstant {

    /** 单文件最大大小 50MB */
    long MAX_FILE_SIZE = 50 * 1024 * 1024L;

    /** 允许上传的文件扩展名（第一阶段仅支持docx） */
    Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".docx",
            ".pdf"
    );

    /** 允许的MIME类型 */
    Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    /** 默认存储路径 */
    String DEFAULT_UPLOAD_PATH = "/data/xiaozhi/files";

    /** 文件状态：待处理 */
    int FILE_STATUS_PENDING = 0;

    /** 文件状态：处理中 */
    int FILE_STATUS_PROCESSING = 1;

    /** 文件状态：已完成 */
    int FILE_STATUS_COMPLETED = 2;
}
