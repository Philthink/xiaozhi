package com.xiaozhi.web.module.correction.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Python AI服务返回的全量纠错结果
 */
@Data
@NoArgsConstructor
public class CorrectionTaskResultDTO {

    /** 状态码 */
    private int code;

    /** 提示信息 */
    private String message;

    /** 返回数据 */
    private ResultData data;

    @lombok.Data
    @NoArgsConstructor
    public static class ResultData {
        /** 纠错列表 */
        private List<CorrectionItem> corrections;

        /** 处理的chunk数量 */
        private int chunksProcessed;

        /** LLM调用次数 */
        private int llmCalls;

        /** 总处理时间(毫秒) */
        private long totalTimeMs;
    }

    @lombok.Data
    @NoArgsConstructor
    public static class CorrectionItem {
        /** 段落序号 */
        private int paragraphIndex;

        /** 句子序号 */
        private int sentenceIndex;

        /** 错误在句子内的字符偏移 */
        private int offset;

        /** 错误原文 */
        private String error;

        /** 修正文本 */
        private String correct;

        /** 错误类型: SPELLING/GRAMMAR/TYPO */
        private String type;

        /** 置信度(0-1) */
        private BigDecimal confidence;

        /** 错误原因说明 */
        private String reason;
    }
}
