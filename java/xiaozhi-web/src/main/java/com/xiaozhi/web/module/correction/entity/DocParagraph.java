package com.xiaozhi.web.module.correction.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档段落实体
 */
@Data
@TableName("doc_paragraph")
public class DocParagraph {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 文档ID */
    private Long documentId;

    /** 段落序号(从0开始) */
    private Integer paragraphIndex;

    /** 段落文本 */
    private String content;

    /** 字符数 */
    private Integer charCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
