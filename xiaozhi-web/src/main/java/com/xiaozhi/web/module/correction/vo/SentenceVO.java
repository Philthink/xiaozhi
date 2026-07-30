package com.xiaozhi.web.module.correction.vo;

import lombok.Data;

/**
 * 句子视图对象
 */
@Data
public class SentenceVO {

    private Long id;

    /** 句序号 */
    private Integer sentenceIndex;

    /** 句子文本 */
    private String content;

    /** 在段落中的起始偏移 */
    private Integer startOffset;

    /** 在段落中的结束偏移 */
    private Integer endOffset;

    /** 字符数 */
    private Integer charCount;
}
