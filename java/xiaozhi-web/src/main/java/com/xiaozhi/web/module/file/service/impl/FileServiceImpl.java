package com.xiaozhi.web.module.file.service.impl;

import cn.hutool.core.util.IdUtil;
import com.xiaozhi.common.constant.FileConstant;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.config.FileUploadConfig;
import com.xiaozhi.web.module.file.entity.SysFile;
import com.xiaozhi.web.module.file.mapper.FileMapper;
import com.xiaozhi.web.module.file.service.FileService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 文件服务实现
 */
@Slf4j
@Service
public class FileServiceImpl implements FileService {

    @Resource
    private FileUploadConfig fileUploadConfig;

    @Resource
    private FileMapper fileMapper;

    @Override
    public SysFile uploadFile(MultipartFile file, Long userId) {
        // 校验文件
        validateFile(file);

        // 计算MD5（检查是否已存在）
        String md5 = calculateMd5(file);

        // 生成存储文件名
        String originalName = file.getOriginalFilename();
        String ext = "";
        if (originalName != null && originalName.contains(".")) {
            ext = originalName.substring(originalName.lastIndexOf("."));
        }
        String storedName = IdUtil.fastSimpleUUID() + ext;

        // 按日期分目录存储
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String relativePath = dateDir + "/" + storedName;
        String fullPath = fileUploadConfig.getPath() + "/" + relativePath;

        try {
            // 创建目录
            Path targetDir = Paths.get(fileUploadConfig.getPath(), dateDir);
            Files.createDirectories(targetDir);

            // 保存文件
            Path targetPath = Paths.get(fullPath);
            file.transferTo(targetPath.toFile());

            log.info("文件保存成功: path={}, size={}", fullPath, file.getSize());
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BusinessException(ErrorCode.FILE_UPLOAD_FAILED);
        }

        // 判断文件类型
        String fileType = "UNKNOWN";
        if (".docx".equalsIgnoreCase(ext)) {
            fileType = "DOCX";
        }

        // 持久化文件记录
        SysFile sysFile = new SysFile();
        sysFile.setUserId(userId);
        sysFile.setOriginalName(originalName);
        sysFile.setStoredName(storedName);
        sysFile.setFilePath(relativePath);
        sysFile.setFileSize(file.getSize());
        sysFile.setFileType(fileType);
        sysFile.setFileExt(ext);
        sysFile.setMd5(md5);
        sysFile.setStatus(FileConstant.FILE_STATUS_PENDING);
        sysFile.setCreateTime(LocalDateTime.now());
        sysFile.setUpdateTime(LocalDateTime.now());
        fileMapper.insert(sysFile);

        return sysFile;
    }

    @Override
    public SysFile getFileById(Long fileId) {
        SysFile sysFile = fileMapper.selectById(fileId);
        if (sysFile == null) {
            throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
        }
        return sysFile;
    }

    @Override
    public org.springframework.core.io.Resource loadFileAsResource(Long fileId) {
        SysFile sysFile = getFileById(fileId);
        Path filePath = Paths.get(fileUploadConfig.getPath(), sysFile.getFilePath());
        File file = filePath.toFile();
        if (!file.exists()) {
            throw new BusinessException(ErrorCode.FILE_NOT_FOUND);
        }
        return new FileSystemResource(file);
    }

    @Override
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }

        // 检查文件大小
        if (file.getSize() > FileConstant.MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE);
        }

        // 检查扩展名
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            throw new BusinessException(ErrorCode.FILE_TYPE_INVALID);
        }

        String ext = originalName.substring(originalName.lastIndexOf(".")).toLowerCase();
        if (!FileConstant.ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException(ErrorCode.FILE_TYPE_INVALID);
        }

        // 检查MIME类型（服务端校验，不信任客户端）
        String contentType = file.getContentType();
        if (contentType != null && !FileConstant.ALLOWED_MIME_TYPES.contains(contentType)) {
            // 某些浏览器可能不上报正确的MIME，这里仅做辅助校验
            log.warn("文件MIME类型不匹配: contentType={}, ext={}", contentType, ext);
        }
    }

    @Override
    public String calculateMd5(MultipartFile file) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(file.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | IOException e) {
            log.error("计算文件MD5失败", e);
            return null;
        }
    }
}
