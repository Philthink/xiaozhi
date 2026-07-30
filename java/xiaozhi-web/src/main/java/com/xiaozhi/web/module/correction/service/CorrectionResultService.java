package com.xiaozhi.web.module.correction.service;

/**
 * 纠错结果处理服务接口
 * 负责二次校验、结果存储、用户确认/忽略
 */
public interface CorrectionResultService {

    /**
     * 用户确认/忽略某个纠错建议
     *
     * @param correctionId 纠错记录ID
     * @param decision     1-接受 2-忽略
     * @param userId       用户ID
     */
    void handleUserDecision(Long correctionId, Integer decision, Long userId);
}
