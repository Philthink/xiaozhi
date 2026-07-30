package com.xiaozhi.web.module.review.vo;

import lombok.Data;

/**
 * 审核结果视图
 */
@Data
public class ReviewResultVO {

    private Long id;
    private Long ruleId;
    private String ruleName;
    private String ruleType;
    private String result;      // PASS/FAIL/NOT_FOUND
    private String docValue;     // Word提取值
    private String refValue;     // 参考值
    private String detail;       // 审核说明
}
