package com.xiaozhi.web.module.correction.service;

import com.xiaozhi.web.module.correction.vo.DocumentDetailVO;
import com.xiaozhi.web.module.correction.vo.DocumentListVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文档服务接口
 * 负责Word文档的上传、解析、查询
 */
public interface DocumentService {

    /**
     * 获取当前用户的所有文档列表
     */
    List<DocumentListVO> listUserDocuments(Long userId);

    /**
     * 上传并解析Word文档
     * 1. 保存文件
     * 2. POI解析为段落+句子结构
     * 3. 持久化到数据库
     *
     * @param file   上传的docx文件
     * @param userId 用户ID
     * @return 文档基本信息
     */
    DocumentDetailVO uploadAndParse(MultipartFile file, Long userId);

    /**
     * 获取文档完整详情（含段落+句子+纠错）
     */
    DocumentDetailVO getDocumentDetail(Long documentId, Long userId);
}
