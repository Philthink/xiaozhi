package com.xiaozhi.web.module.file.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.common.CurrentUserHolder;
import com.xiaozhi.web.module.file.entity.SysFile;
import com.xiaozhi.web.module.file.service.FileService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/file")
public class FileController {

    @Resource
    private FileService fileService;

    /**
     * 上传文件
     * POST /api/file/upload
     */
    @PostMapping("/upload")
    public Result<SysFile> uploadFile(@RequestParam("file") MultipartFile file) {
        Long userId = CurrentUserHolder.getUserId();
        SysFile sysFile = fileService.uploadFile(file, userId);
        return Result.success("上传成功", sysFile);
    }

    /**
     * 下载文件
     * GET /api/file/{id}/download
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<org.springframework.core.io.Resource> downloadFile(@PathVariable Long id) {
        SysFile sysFile = fileService.getFileById(id);
        org.springframework.core.io.Resource resource = fileService.loadFileAsResource(id);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + sysFile.getOriginalName() + "\"")
                .body(resource);
    }

    /**
     * 获取文件信息
     * GET /api/file/{id}
     */
    @GetMapping("/{id}")
    public Result<SysFile> getFile(@PathVariable Long id) {
        SysFile sysFile = fileService.getFileById(id);
        return Result.success(sysFile);
    }
}
