package com.xiaozhi.web.module.correction.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档句子实体
 */
@Data
@TableName("doc_sentence")
public class DocSentence {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 段落ID */
    private Long paragraphId;

    /** 文档ID(冗余) */
    private Long documentId;

    /** 句序号(从0开始) */
    private Integer sentenceIndex;

    /** 句子文本 */
    private String content;

    /** 在段落中的起始偏移 */
    private Integer startOffset;

    /** 在段落中的结束偏移 */
    private Integer endOffset;

    /** 字符数 */
    private Integer charCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
