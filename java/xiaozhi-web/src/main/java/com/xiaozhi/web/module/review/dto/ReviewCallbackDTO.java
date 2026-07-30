package com.xiaozhi.web.module.review.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * Python Worker 回调Java的数据结构
 */
@Data
public class ReviewCallbackDTO {

    /** 任务ID */
    @JsonProperty("task_id")
    private Long taskId;

    /** 状态: completed/failed */
    private String status;

    /** 错误信息 */
    @JsonProperty("error_message")
    private String errorMessage;

    /** 审核结果列表 */
    private List<CallbackResultItem> results;

    @Data
    public static class CallbackResultItem {
        @JsonProperty("rule_id")
        private Long ruleId;
        @JsonProperty("rule_type")
        private String ruleType;
        @JsonProperty("rule_name")
        private String ruleName;
        @JsonProperty("result")
        private String result;
        // PASS/FAIL/NOT_FOUND
        @JsonProperty("doc_value")
        private String docValue;    // Word提取值
        @JsonProperty("ref_value")
        private String refValue;    // 参考值
        private String detail;       // 审核说明
    }
}
