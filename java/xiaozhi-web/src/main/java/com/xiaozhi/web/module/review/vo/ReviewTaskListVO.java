package com.xiaozhi.web.module.review.vo;

import lombok.Data;

/**
 * 审核任务列表视图
 */
@Data
public class ReviewTaskListVO {

    private Long id;
    private String taskName;
    private Integer totalRules;
    private Integer passedRules;
    private Integer failedRules;
    private Integer notFoundRules;
    private Integer taskStatus;
    private String errorMessage;
    private String createTime;

    /** 排队位置 */
    private Integer queuePosition;
}
