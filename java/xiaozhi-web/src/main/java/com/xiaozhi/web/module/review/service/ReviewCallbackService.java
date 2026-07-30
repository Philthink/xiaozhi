package com.xiaozhi.web.module.review.service;

import com.xiaozhi.web.module.review.dto.ReviewCallbackDTO;

/**
 * Python回调处理服务
 */
public interface ReviewCallbackService {

    /** 处理Python回调 */
    void handleCallback(ReviewCallbackDTO dto);
}
