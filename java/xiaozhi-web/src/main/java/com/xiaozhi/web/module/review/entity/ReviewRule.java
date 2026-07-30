package com.xiaozhi.web.module.review.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审核规则配置实体
 */
@Data
@TableName("review_rule")
public class ReviewRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规则名称 */
    private String ruleName;

    /** 类型: SEMANTIC/FORMULA/SQL */
    private String ruleType;

    /** 是否启用: 0禁用 1启用 */
    private Integer enabled;

    /** 规则配置(JSON) */
    private String configJson;

    /** 排序号 */
    private Integer sortOrder;

    /** 创建人(管理员ID) */
    private Long createBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
