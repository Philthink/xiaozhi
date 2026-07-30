package com.xiaozhi.web.module.correction.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.common.CurrentUserHolder;
import com.xiaozhi.web.module.correction.dto.ConfirmCorrectionDTO;
import com.xiaozhi.web.module.correction.service.CorrectionResultService;
import com.xiaozhi.web.module.correction.service.CorrectionTaskService;
import com.xiaozhi.web.module.correction.service.DocumentService;
import com.xiaozhi.web.module.correction.service.WordExportService;
import com.xiaozhi.web.module.correction.vo.DocumentDetailVO;
import com.xiaozhi.web.module.correction.vo.DocumentListVO;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文档纠错 Controller
 * <p>
 * 提供Word文档纠错的全部REST API：
 * - 上传+解析文档
 * - 提交AI纠错任务
 * - 查看文档详情（含段落/句子/错误标记）
 * - 确认/忽略纠错建议
 */
@Slf4j
@RestController
@RequestMapping("/api/correction")
public class CorrectionController {

    @Resource
    private DocumentService documentService;

    @Resource
    private CorrectionTaskService correctionTaskService;

    @Resource
    private CorrectionResultService correctionResultService;

    @Resource
    private WordExportService wordExportService;

    /**
     * 获取当前用户的文档纠错历史列表
     * GET /api/correction/list
     */
    @GetMapping("/list")
    public Result<java.util.List<DocumentListVO>> listDocuments() {
        Long userId = CurrentUserHolder.getUserId();
        java.util.List<DocumentListVO> list = documentService.listUserDocuments(userId);
        return Result.success(list);
    }

    /**
     * 上传并解析Word文档
     * POST /api/correction/upload
     * <p>
     * 1. 保存文件
     * 2. POI解析为段落+句子结构
     * 3. 返回文档基本信息
     */
    @PostMapping("/upload")
    public Result<DocumentDetailVO> uploadDocument(@RequestParam("file") MultipartFile file) {
        Long userId = CurrentUserHolder.getUserId();
        DocumentDetailVO detail = documentService.uploadAndParse(file, userId);
        return Result.success("文档上传并解析成功", detail);
    }

    /**
     * 提交文档到AI纠错
     * POST /api/correction/{docId}/submit
     * <p>
     * 触发限流检查，异步调用Python AI服务
     */
    @PostMapping("/{docId}/submit")
    public Result<Void> submitCorrection(@PathVariable("docId") Long docId) {
        correctionTaskService.submitCorrectionTask(docId);
        return Result.success("纠错任务已提交");
    }

    /**
     * 获取文档详情（含段落+句子+纠错）
     * GET /api/correction/{docId}/detail
     * <p>
     * 前端根据此接口返回的数据渲染全文预览和错误标记
     */
    @GetMapping("/{docId}/detail")
    public Result<DocumentDetailVO> getDocumentDetail(@PathVariable("docId") Long docId) {
        Long userId = CurrentUserHolder.getUserId();
        DocumentDetailVO detail = documentService.getDocumentDetail(docId, userId);
        return Result.success(detail);
    }

    /**
     * 获取文档任务状态
     * GET /api/correction/{docId}/status
     */
    @GetMapping("/{docId}/status")
    public Result<DocumentDetailVO> getDocumentStatus(@PathVariable("docId") Long docId) {
        Long userId = CurrentUserHolder.getUserId();
        DocumentDetailVO detail = documentService.getDocumentDetail(docId, userId);
        return Result.success(detail);
    }

    /**
     * 用户确认/忽略纠错建议
     * POST /api/correction/confirm
     */
    @PostMapping("/confirm")
    public Result<Void> confirmCorrection(@Valid @RequestBody ConfirmCorrectionDTO dto) {
        Long userId = CurrentUserHolder.getUserId();
        correctionResultService.handleUserDecision(dto.getCorrectionId(), dto.getDecision(), userId);
        return Result.success("操作成功");
    }

    /**
     * 下载修正版Word文档
     * GET /api/correction/{docId}/export
     * <p>
     * 根据用户已接受的纠错建议生成修正版docx
     */
    @GetMapping("/{docId}/export")
    public org.springframework.http.ResponseEntity<org.springframework.core.io.Resource> exportCorrected(@PathVariable("docId") Long docId) {
        org.springframework.core.io.Resource resource = wordExportService.exportCorrectedWord(docId);
        if (resource == null) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        return org.springframework.http.ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"corrected.docx\"")
                .body(resource);
    }
}
