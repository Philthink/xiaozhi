package com.xiaozhi.web.module.review.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.module.review.dto.ReviewCallbackDTO;
import com.xiaozhi.web.module.review.service.ReviewCallbackService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

/**
 * Python Worker 异步回调 Controller
 * <p>
 * Python OCR + LLM 处理完成后调此接口返回结果。
 * 使用内网Token验证，排除在Auth拦截器之外。
 */
@Slf4j
@RestController
@RequestMapping("/api/review")
public class ReviewCallbackController {

    @Value("${review.callback-token:xiaozhi-internal-review-token}")
    private String callbackToken;

    @Resource
    private ReviewCallbackService reviewCallbackService;

    /**
     * Python回调接口
     * POST /api/review/callback
     */
    @PostMapping("/callback")
    public Result<Void> receiveCallback(
            @RequestBody ReviewCallbackDTO dto,
            @RequestHeader("X-Internal-Token") String token) {

        // 验证内网Token
        if (!callbackToken.equals(token)) {
            log.warn("回调Token验证失败");
            return Result.error(403, "Forbidden");
        }

        log.info("收到Python回调: taskId={}, status={}", dto.getTaskId(), dto.getStatus());
        reviewCallbackService.handleCallback(dto);
        return Result.success();
    }
}
