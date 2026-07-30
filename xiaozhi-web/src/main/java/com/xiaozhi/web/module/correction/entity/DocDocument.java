package com.xiaozhi.web.module.correction.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文档纠错任务实体
 */
@Data
@TableName("doc_document")
public class DocDocument {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 文件表ID */
    private Long fileId;

    /** 文档标题 */
    private String title;

    /** 总段落数 */
    private Integer totalParagraphs;

    /** 总句子数 */
    private Integer totalSentences;

    /** 纠错总数 */
    private Integer totalCorrections;

    /** 已接受修改数 */
    private Integer acceptedCount;

    /** 已忽略数 */
    private Integer ignoredCount;

    /** 任务状态: 0待提交 1AI处理中 2AI已完成 3已完结 */
    private Integer taskStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
