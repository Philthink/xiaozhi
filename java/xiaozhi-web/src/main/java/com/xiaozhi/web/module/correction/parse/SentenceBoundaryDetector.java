package com.xiaozhi.web.module.correction.parse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 中文句子边界识别器
 * <p>
 * 负责将段落文本按句子边界（句号、问号、感叹号、省略号、换行等）拆分为句子列表，
 * 并计算每个句子在段落中的字符偏移位置。
 * <p>
 * 边界规则：
 * - 中文终止符： 。！？…\n\r
 * - 英文终止符： . ! ?（需排除小数点场景如 3.14）
 * - 连续终止符合并（如 "！？""……"）
 */
@Slf4j
@Component
public class SentenceBoundaryDetector {

    /** 中文句子终止符 */
    private static final Set<Character> SENTENCE_ENDERS = Set.of(
            '。', '！', '？', '…', '\n', '\r'
    );

    /** 英文句子终止符（在中文文档中也可能出现） */
    private static final Set<Character> ENG_ENDERS = Set.of(
            '.', '!', '?'
    );

    /**
     * 将段落文本按句子边界拆分
     *
     * @param text 段落完整文本
     * @return 句子拆分结果列表（包含内容、起始偏移、结束偏移）
     */
    public List<SentenceSplit> split(String text) {
        List<SentenceSplit> result = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return result;
        }

        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            boolean isEnd = false;

            // 检查中文终止符
            if (SENTENCE_ENDERS.contains(c)) {
                isEnd = true;
            }
            // 检查英文终止符（需排除数字上下文）
            else if (ENG_ENDERS.contains(c)) {
                isEnd = isEnglishEndPunctuation(text, i);
            }

            if (isEnd) {
                int end = i + 1;
                // 合并多个连续终止符（如 "！？" "……" 等）
                while (end < text.length() && isAnyEndPunctuation(text.charAt(end))) {
                    end++;
                }
                // 提取句子（包含终止符）
                result.add(new SentenceSplit(text.substring(start, end), start, end));
                start = end;
                i = end - 1; // 外层for循环会自增
            }
        }

        // 处理最后剩余的文本（不完整句子也保留）
        if (start < text.length()) {
            result.add(new SentenceSplit(text.substring(start), start, text.length()));
        }

        return result;
    }

    /**
     * 判断英文句号/感叹号/问号是否确实是句子边界
     */
    private boolean isEnglishEndPunctuation(String text, int index) {
        char c = text.charAt(index);
        if (c == '.') {
            // 数字中间的小数点（如 3.14）不是句子边界
            if (index > 0 && index < text.length() - 1) {
                char prev = text.charAt(index - 1);
                char next = text.charAt(index + 1);
                if (Character.isDigit(prev) && Character.isDigit(next)) {
                    return false; // 数字中的小数点
                }
            }
            // 省略号（...）由前面中文省略号处理，英文省略号也视为边界
            return true;
        }
        // ! 和 ? 通常就是句子边界
        return true;
    }

    /**
     * 判断字符是否为任何句子结束标点
     */
    private boolean isAnyEndPunctuation(char c) {
        return SENTENCE_ENDERS.contains(c) || ENG_ENDERS.contains(c);
    }

    /**
     * 句子拆分结果
     */
    @Data
    @AllArgsConstructor
    public static class SentenceSplit {
        /** 句子文本内容 */
        private String content;
        /** 在段落中的起始偏移 */
        private int startOffset;
        /** 在段落中的结束偏移 */
        private int endOffset;
    }
}
