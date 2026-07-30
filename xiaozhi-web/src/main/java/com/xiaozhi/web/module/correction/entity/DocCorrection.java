package com.xiaozhi.web.module.correction.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 纠错记录实体
 */
@Data
@TableName("doc_correction")
public class DocCorrection {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 文档ID */
    private Long documentId;

    /** 段落ID */
    private Long paragraphId;

    /** 句子ID */
    private Long sentenceId;

    /** 段落序号(冗余) */
    private Integer paragraphIndex;

    /** 句子序号(冗余) */
    private Integer sentenceIndex;

    /** 错误在句子内的字符起始偏移 */
    private Integer offsetStart;

    /** 错误在句子内的字符结束偏移 */
    private Integer offsetEnd;

    /** 错误原文 */
    private String originalText;

    /** 建议修正词 */
    private String correctedText;

    /** 错误类型: SPELLING/GRAMMAR/TYPO */
    private String errorType;

    /** LLM置信度(0-1) */
    private BigDecimal confidence;

    /** Java二次校验: 0待校验 1通过 2不通过 */
    private Integer validated;

    /** 用户决定: 0未处理 1已接受 2已忽略 */
    private Integer userDecision;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
