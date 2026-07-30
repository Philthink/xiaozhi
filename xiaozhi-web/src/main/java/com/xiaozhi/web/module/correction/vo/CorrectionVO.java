package com.xiaozhi.web.module.correction.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 纠错记录视图对象
 */
@Data
public class CorrectionVO {

    private Long id;

    /** 段落序号 */
    private Integer paragraphIndex;

    /** 句子序号 */
    private Integer sentenceIndex;

    /** 错误在句子内的起始偏移 */
    private Integer offsetStart;

    /** 错误在句子内的结束偏移 */
    private Integer offsetEnd;

    /** 错误原文 */
    private String originalText;

    /** 建议修正词 */
    private String correctedText;

    /** 错误类型 */
    private String errorType;

    /** 置信度 */
    private BigDecimal confidence;

    /** 二次校验: 0待校验 1通过 2不通过 */
    private Integer validated;

    /** 用户决定: 0未处理 1已接受 2已忽略 */
    private Integer userDecision;
}
