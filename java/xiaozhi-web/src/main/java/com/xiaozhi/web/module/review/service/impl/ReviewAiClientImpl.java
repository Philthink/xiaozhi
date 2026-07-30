package com.xiaozhi.web.module.review.service.impl;

import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.config.AiClientConfig;
import com.xiaozhi.web.module.review.dto.ReviewAiSubmitDTO;
import com.xiaozhi.web.module.review.service.ReviewAiClient;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

/**
 * Python AI服务调用实现
 * 将审核任务提交给Python（异步，Python完成后回调Java）
 */
@Slf4j
@Service
public class ReviewAiClientImpl implements ReviewAiClient {

    @Resource
    private AiClientConfig aiClientConfig;

    private final RestTemplate restTemplate;

    public ReviewAiClientImpl() {
        org.springframework.http.client.SimpleClientHttpRequestFactory factory =
                new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public void submitReview(ReviewAiSubmitDTO task) {
        String url = aiClientConfig.getUrl() + "/ai/review/submit";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<ReviewAiSubmitDTO> request = new HttpEntity<>(task, headers);

        log.info("提交审核任务到Python: taskId={}, rules={}, callbackUrl={}",
                task.getTaskId(), task.getRules().size(), task.getCallbackUrl());

        // 打印请求体确认字段命名（方便调试422）
        try {
            String jsonBody = new com.fasterxml.jackson.databind.ObjectMapper()
                    .writerWithDefaultPrettyPrinter().writeValueAsString(task);
            log.debug("审核请求JSON: {}", jsonBody);
        } catch (Exception ignored) {}

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    url, HttpMethod.POST, request, String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("审核任务提交成功: taskId={}", task.getTaskId());
            } else {
                log.error("提交审核任务失败: taskId={}, status={}", task.getTaskId(), response.getStatusCode());
                throw new BusinessException(ErrorCode.AI_SERVICE_ERROR);
            }
        } catch (HttpClientErrorException e) {
            log.error("Python服务返回错误: taskId={}, status={}, body={}",
                    task.getTaskId(), e.getStatusCode(), e.getResponseBodyAsString(), e);
            throw new BusinessException(ErrorCode.AI_SERVICE_ERROR);
        } catch (Exception e) {
            log.error("调用Python审核服务失败: taskId={}, error={}", task.getTaskId(), e.getMessage(), e);
            throw new BusinessException(ErrorCode.AI_SERVICE_ERROR);
        }
    }
}
