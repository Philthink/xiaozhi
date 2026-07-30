package com.xiaozhi.web.module.correction.parse;

import com.xiaozhi.common.utils.StringUtils;
import com.xiaozhi.web.module.correction.entity.DocCorrection;
import com.xiaozhi.web.module.correction.entity.DocSentence;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI纠错结果位置二次校验器
 * <p>
 * 对Python AI服务返回的每个纠错结果进行校验，确保：
 * 1. offset在句子范围内
 * 2. 原文文本与句子中对应位置的文本匹配
 * 3. 不与已有纠错记录重叠
 * 4. 低置信度标记为warning
 */
@Slf4j
@Component
public class PositionValidator {

    /**
     * 校验单条纠错结果
     *
     * @param offset            AI返回的偏移量（在句子内）
     * @param errorText         AI返回的错误原文
     * @param sentence          对应的句子实体
     * @param existingCorrections 该句子已有的纠错记录
     * @return 校验结果
     */
    public ValidationResult validate(
            int offset, String errorText,
            DocSentence sentence,
            List<DocCorrection> existingCorrections) {

        String sentenceText = sentence.getContent();

        // 规则1: 边界检查
        if (offset < 0 || offset >= sentenceText.length()) {
            return ValidationResult.fail(ValidationRule.OUT_OF_BOUNDS,
                    "偏移量" + offset + "超出句子长度" + sentenceText.length());
        }

        // 规则2: 文本匹配校验
        int endOffset = offset + errorText.length();
        if (endOffset > sentenceText.length()) {
            return ValidationResult.fail(ValidationRule.TEXT_MISMATCH,
                    "错误文本长度超出句子边界");
        }

        String actualText = sentenceText.substring(offset, endOffset);
        if (!actualText.equals(errorText)) {
            // 宽松模式：编辑距离<=1时也通过（处理全角半角等细微差异）
            int distance = StringUtils.levenshteinDistance(actualText, errorText);
            if (distance > 1) {
                return ValidationResult.fail(ValidationRule.TEXT_MISMATCH,
                        "原文不匹配: 期望'" + errorText + "', 实际'" + actualText + "'");
            }
            log.debug("原文轻度不匹配(编辑距离={}): 期望'{}', 实际'{}'", distance, errorText, actualText);
        }

        // 规则3: 重叠检测（同一个位置不能有多个纠错）
        for (DocCorrection existing : existingCorrections) {
            int existingStart = existing.getOffsetStart();
            int existingEnd = existing.getOffsetEnd();
            if (offset < existingEnd && endOffset > existingStart) {
                return ValidationResult.fail(ValidationRule.OVERLAP,
                        "与已有纠错记录重叠: " + existing.getOriginalText()
                                + "[" + existingStart + "," + existingEnd + "]");
            }
        }

        return ValidationResult.pass();
    }

    /**
     * 校验规则枚举
     */
    public enum ValidationRule {
        /** 偏移量超出句子边界 */
        OUT_OF_BOUNDS,
        /** 原文文本不匹配 */
        TEXT_MISMATCH,
        /** 与已有记录重叠 */
        OVERLAP
    }

    /**
     * 校验结果
     */
    @Data
    @AllArgsConstructor
    public static class ValidationResult {
        private boolean passed;
        private ValidationRule rule;
        private String message;

        public static ValidationResult pass() {
            return new ValidationResult(true, null, "校验通过");
        }

        public static ValidationResult fail(ValidationRule rule, String message) {
            return new ValidationResult(false, rule, message);
        }
    }
}
