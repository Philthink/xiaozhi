package com.xiaozhi.web.module.review.service;

import com.xiaozhi.web.module.review.dto.ReviewAiSubmitDTO;

/**
 * Python AI服务调用客户端
 */
public interface ReviewAiClient {

    /** 提交审核任务到Python（异步） */
    void submitReview(ReviewAiSubmitDTO task);
}
