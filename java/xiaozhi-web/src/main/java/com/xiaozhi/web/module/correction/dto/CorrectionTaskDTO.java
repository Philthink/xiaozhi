package com.xiaozhi.web.module.correction.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 发送给Python AI服务的完整文档结构
 * Java将解析后的段落列表一次性提交给Python
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CorrectionTaskDTO {

    /** 文档ID（透传给Python，用于日志） */
    private String documentId;

    /** 段落列表 */
    private List<ParagraphItem> paragraphs;

    /** 处理选项 */
    private TaskOptions options;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParagraphItem {
        /** 段落序号 */
        private int index;
        /** 段落文本 */
        private String text;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaskOptions {
        /** chunk目标大小（字符数） */
        private int chunkSize = 1000;
        /** chunk间重叠的句子数 */
        private int overlapSentences = 1;
        /** 语言 */
        private String language = "zh-CN";
    }

    /**
     * 快速构建任务
     */
    public static CorrectionTaskDTO build(String documentId, List<ParagraphItem> paragraphs) {
        return new CorrectionTaskDTO(documentId, paragraphs, new TaskOptions());
    }
}
