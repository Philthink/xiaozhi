package com.xiaozhi.common.constant;

/**
 * 文档纠错相关常量
 */
public interface CorrectionConstant {

    /** 任务状态：待提交 */
    int TASK_STATUS_PENDING = 0;

    /** 任务状态：AI处理中 */
    int TASK_STATUS_PROCESSING = 1;

    /** 任务状态：AI已完成 */
    int TASK_STATUS_COMPLETED = 2;

    /** 任务状态：已完结（用户确认后） */
    int TASK_STATUS_FINISHED = 3;

    /** 最大并发AI任务数 */
    int MAX_CONCURRENT_TASKS = 3;

    /** 纠错上限：单个文档最多5000个纠错 */
    int MAX_CORRECTIONS_PER_DOC = 5000;

    /** 错误类型：错别字 */
    String ERROR_TYPE_SPELLING = "SPELLING";

    /** 错误类型：语法 */
    String ERROR_TYPE_GRAMMAR = "GRAMMAR";

    /** 错误类型：打字错误 */
    String ERROR_TYPE_TYPO = "TYPO";

    /** 二次校验通过 */
    int VALIDATED_PASS = 1;

    /** 二次校验不通过 */
    int VALIDATED_FAIL = 2;

    /** 用户决定：未处理 */
    int USER_DECISION_PENDING = 0;

    /** 用户决定：已接受 */
    int USER_DECISION_ACCEPTED = 1;

    /** 用户决定：已忽略 */
    int USER_DECISION_IGNORED = 2;
}
