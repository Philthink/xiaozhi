package com.xiaozhi.web.module.correction.service;

/**
 * 纠错任务编排服务接口
 * 负责提交文档给AI纠错、限流、轮询状态
 */
public interface CorrectionTaskService {

    /**
     * 提交文档纠错任务
     * 1. 检查限流（当前处理中的任务数 < 最大并发数）
     * 2. 更新文档状态为"AI处理中"
     * 3. 异步调用Python AI服务
     * 4. 处理返回结果
     *
     * @param documentId 文档ID
     */
    void submitCorrectionTask(Long documentId);
}
