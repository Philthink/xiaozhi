package com.xiaozhi.web.module.review.dto;

import lombok.Data;

import java.util.List;

/**
 * Python Worker 回调Java的数据结构
 */
@Data
public class ReviewCallbackDTO {

    /** 任务ID */
    private Long taskId;

    /** 状态: completed/failed */
    private String status;

    /** 错误信息 */
    private String errorMessage;

    /** 审核结果列表 */
    private List<CallbackResultItem> results;

    @Data
    public static class CallbackResultItem {
        private Long ruleId;
        private String ruleType;
        private String ruleName;
        private String result;      // PASS/FAIL/NOT_FOUND
        private String docValue;    // Word提取值
        private String refValue;    // 参考值
        private String detail;       // 审核说明
    }
}
