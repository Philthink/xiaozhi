package com.xiaozhi.web.module.file.service;

import com.xiaozhi.web.module.file.entity.SysFile;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务接口
 */
public interface FileService {

    /**
     * 上传文件
     * @param file 上传的文件
     * @param userId 用户ID
     * @return 文件实体
     */
    SysFile uploadFile(MultipartFile file, Long userId);

    /**
     * 根据ID获取文件
     */
    SysFile getFileById(Long fileId);

    /**
     * 获取文件资源（用于下载）
     */
    Resource loadFileAsResource(Long fileId);

    /**
     * 校验文件类型是否允许
     */
    void validateFile(MultipartFile file);

    /**
     * 计算文件MD5
     */
    String calculateMd5(MultipartFile file);
}
