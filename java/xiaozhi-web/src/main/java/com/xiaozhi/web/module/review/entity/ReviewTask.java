package com.xiaozhi.web.module.review.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核任务实体
 */
@Data
@TableName("review_task")
public class ReviewTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 创建人ID */
    private Long userId;

    /** 任务名称 */
    private String taskName;

    /** 待审核Word文件ID */
    private Long docFileId;

    /** 参考PDF文件ID */
    private Long refFileId;

    /** 总规则数 */
    private Integer totalRules;

    /** 通过数 */
    private Integer passedRules;

    /** 未通过数 */
    private Integer failedRules;

    /** 未检测到数 */
    private Integer notFoundRules;

    /** 状态: 0待处理 1PDF处理中 2AI审核中 3已完成 4失败 */
    private Integer taskStatus;

    /** 失败原因 */
    private String errorMessage;

    /** 重试次数 */
    private Integer retryCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
