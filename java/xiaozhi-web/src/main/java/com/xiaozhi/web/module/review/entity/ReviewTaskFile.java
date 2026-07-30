package com.xiaozhi.web.module.review.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核任务文件关联实体
 */
@Data
@TableName("review_task_file")
public class ReviewTaskFile {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务ID */
    private Long taskId;

    /** 文件ID */
    private Long fileId;

    /** 文件类型: DOC/REF_PDF */
    private String fileType;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
