package com.xiaozhi.web.module.review.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核结果明细实体
 */
@Data
@TableName("review_result")
public class ReviewResult {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 任务ID */
    private Long taskId;

    /** 规则ID */
    private Long ruleId;

    /** 规则名称 */
    private String ruleName;

    /** 规则类型 */
    private String ruleType;

    /** 结果: PASS/FAIL/NOT_FOUND */
    private String result;

    /** Word文档中提取的值 */
    private String docValue;

    /** 参考值 */
    private String refValue;

    /** 审核详情 */
    private String detail;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
