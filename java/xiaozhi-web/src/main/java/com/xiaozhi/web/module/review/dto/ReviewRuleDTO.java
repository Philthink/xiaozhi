package com.xiaozhi.web.module.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 审核规则增改请求
 */
@Data
public class ReviewRuleDTO {

    @NotBlank(message = "规则名称不能为空")
    private String ruleName;

    @NotBlank(message = "规则类型不能为空")
    private String ruleType; // SEMANTIC/FORMULA/SQL

    private Integer enabled = 1;

    @NotBlank(message = "规则配置不能为空")
    private String configJson; // JSON字符串

    private Integer sortOrder = 0;
}
