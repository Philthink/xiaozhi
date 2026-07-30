package com.xiaozhi.web.module.review.vo;

import lombok.Data;

import java.util.List;

/**
 * 审核任务详情视图（含审核结果）
 */
@Data
public class ReviewTaskVO {

    private Long id;
    private String taskName;
    private Integer totalRules;
    private Integer passedRules;
    private Integer failedRules;
    private Integer notFoundRules;
    private Integer taskStatus;
    private String errorMessage;
    private String createTime;

    /** 排队位置（仅在 status=0 时有意义） */
    private Integer queuePosition;

    /** 待审核文档内容 */
    private String docContent;

    /** 审核结果列表 */
    private List<ReviewResultVO> results;
}
