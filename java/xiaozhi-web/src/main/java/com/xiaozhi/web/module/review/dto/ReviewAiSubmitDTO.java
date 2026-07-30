package com.xiaozhi.web.module.review.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Java发送给Python AI服务的审核任务请求
 *
 * 字段显式使用 @JsonProperty 指定 snake_case 命名，
 * 以匹配 Python Pydantic 模型的字段名。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReviewAiSubmitDTO {

    /** 任务ID */
    @JsonProperty("task_id")
    private Long taskId;

    /** 回调地址（Python处理完成后调此接口通知Java） */
    @JsonProperty("callback_url")
    private String callbackUrl;

    /** 回调鉴权Token */
    @JsonProperty("callback_token")
    private String callbackToken;

    /** Word文档段落（List<dict> Python直接解析） */
    @JsonProperty("doc_paragraphs")
    private List<ParagraphItem> docParagraphs;

    /** PDF文件路径（Python读取做OCR） */
    @JsonProperty("ref_pdf_path")
    private String refPdfPath;

    /** 审核规则列表 */
    @JsonProperty("rules")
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
        @JsonProperty("rule_id")
        private Long ruleId;

        @JsonProperty("rule_type")
        private String ruleType;  // SEMANTIC/FORMULA/SQL

        @JsonProperty("config_json")
        private String configJson;
    }
}
