package com.xiaozhi.web.module.review.service.impl;

import com.xiaozhi.web.module.review.dto.ReviewCallbackDTO;
import com.xiaozhi.web.module.review.entity.ReviewResult;
import com.xiaozhi.web.module.review.entity.ReviewTask;
import com.xiaozhi.web.module.review.mapper.ReviewResultMapper;
import com.xiaozhi.web.module.review.mapper.ReviewTaskMapper;
import com.xiaozhi.web.module.review.service.ReviewCallbackService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Python回调处理实现
 */
@Slf4j
@Service
public class ReviewCallbackServiceImpl implements ReviewCallbackService {

    @Resource
    private ReviewTaskMapper reviewTaskMapper;

    @Resource
    private ReviewResultMapper reviewResultMapper;

    @Resource
    private ReviewTaskServiceImpl reviewTaskService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleCallback(ReviewCallbackDTO dto) {
        log.info("收到审核回调: taskId={}, status={}, results={}",
                dto.getTaskId(), dto.getStatus(), dto.getResults() != null ? dto.getResults().size() : 0);

        ReviewTask task = reviewTaskMapper.selectById(dto.getTaskId());
        if (task == null) {
            log.warn("回调任务不存在: taskId={}", dto.getTaskId());
            return;
        }

        // 已完结的任务不再处理重复回调
        if (task.getTaskStatus() == 3) {
            log.warn("任务已完结，忽略重复回调: taskId={}", dto.getTaskId());
            return;
        }

        if ("failed".equals(dto.getStatus())) {
            task.setTaskStatus(4);
            task.setErrorMessage(dto.getErrorMessage());
            reviewTaskMapper.updateById(task);
            // 释放信号量，允许队列继续消费
            reviewTaskService.releaseSemaphore();
            log.info("审核任务失败: taskId={}, error={}", dto.getTaskId(), dto.getErrorMessage());
            return;
        }

        // 存储审核结果
        if (dto.getResults() != null && !dto.getResults().isEmpty()) {
            int passed = 0, failed = 0, notFound = 0;
            List<ReviewResult> results = new ArrayList<>();

            for (ReviewCallbackDTO.CallbackResultItem item : dto.getResults()) {
                ReviewResult r = new ReviewResult();
                r.setTaskId(dto.getTaskId());
                r.setRuleId(item.getRuleId());
                r.setRuleName(item.getRuleName());
                r.setRuleType(item.getRuleType());
                r.setResult(item.getResult());
                r.setDocValue(item.getDocValue());
                r.setRefValue(item.getRefValue());
                r.setDetail(item.getDetail());
                results.add(r);

                switch (item.getResult()) {
                    case "PASS" -> passed++;
                    case "FAIL" -> failed++;
                    default -> notFound++;
                }
            }

            reviewResultMapper.batchInsert(results);

            task.setTaskStatus(3);
            task.setTotalRules(results.size());
            task.setPassedRules(passed);
            task.setFailedRules(failed);
            task.setNotFoundRules(notFound);
        } else {
            task.setTaskStatus(3);
            task.setTotalRules(0);
            task.setPassedRules(0);
            task.setFailedRules(0);
            task.setNotFoundRules(0);
        }

        reviewTaskMapper.updateById(task);

        // 释放信号量 + 触发队列消费
        reviewTaskService.releaseSemaphore();

        log.info("审核任务完成: taskId={}, PASS={}, FAIL={}, NOT_FOUND={}",
                dto.getTaskId(), task.getPassedRules(), task.getFailedRules(), task.getNotFoundRules());
    }
}
