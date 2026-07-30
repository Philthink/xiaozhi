package com.xiaozhi.web.module.review.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Java发送给Python AI服务的审核任务请求
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewAiSubmitDTO {

    /** 任务ID */
    private Long taskId;

    /** 回调地址（Python处理完成后调此接口通知Java） */
    private String callbackUrl;

    /** 回调鉴权Token */
    private String callbackToken;

    /** Word文档段落 */
    private List<ParagraphItem> docParagraphs;

    /** PDF文件路径（Python读取做OCR） */
    private String refPdfPath;

    /** 审核规则列表 */
    private List<RuleItem> rules;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParagraphItem {
        private int index;
        private String text;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleItem {
        private Long ruleId;
        private String ruleType;  // SEMANTIC/FORMULA/SQL
        private String configJson;
    }
}
