package com.xiaozhi.web.module.review.vo;

import lombok.Data;

/**
 * 审核规则视图
 */
@Data
public class ReviewRuleVO {

    private Long id;
    private String ruleName;
    private String ruleType;
    private Integer enabled;
    private String configJson;
    private Integer sortOrder;
    private String createTime;
}
