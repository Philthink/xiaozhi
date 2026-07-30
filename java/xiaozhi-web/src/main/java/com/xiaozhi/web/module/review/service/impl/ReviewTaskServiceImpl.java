package com.xiaozhi.web.module.review.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.config.AiClientConfig;
import com.xiaozhi.web.config.FileUploadConfig;
import com.xiaozhi.web.module.review.dto.ReviewAiSubmitDTO;
import com.xiaozhi.web.module.review.entity.ReviewResult;
import com.xiaozhi.web.module.review.entity.ReviewRule;
import com.xiaozhi.web.module.review.entity.ReviewTask;
import com.xiaozhi.web.module.review.mapper.ReviewRuleMapper;
import com.xiaozhi.web.module.review.mapper.ReviewResultMapper;
import com.xiaozhi.web.module.review.mapper.ReviewTaskMapper;
import com.xiaozhi.web.module.review.service.ReviewAiClient;
import com.xiaozhi.web.module.review.service.ReviewRuleService;
import com.xiaozhi.web.module.review.service.ReviewTaskService;
import com.xiaozhi.web.module.review.vo.ReviewResultVO;
import com.xiaozhi.web.module.review.vo.ReviewTaskListVO;
import com.xiaozhi.web.module.review.vo.ReviewTaskVO;
import com.xiaozhi.web.module.file.entity.SysFile;
import com.xiaozhi.web.module.file.service.FileService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 审核任务编排实现
 * 限流 + 提交Python + 超时检测
 */
@Slf4j
@Service
public class ReviewTaskServiceImpl implements ReviewTaskService {

    @Value("${review.timeout-minutes:30}")
    private int timeoutMinutes;

    @Resource
    private ReviewRuleService reviewRuleService;

    @Resource
    private ReviewTaskMapper reviewTaskMapper;

    @Resource
    private ReviewResultMapper reviewResultMapper;

    @Resource
    private ReviewAiClient reviewAiClient;

    @Resource
    private FileService fileService;

    @Resource
    private ReviewRuleMapper reviewRuleMapper;

    @Resource
    private AiClientConfig aiClientConfig;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewTaskVO createTask(String taskName, MultipartFile docFile, MultipartFile refFile,
                                   String ruleIds, Long userId) {
        // 1. 上传文件
        SysFile doc = fileService.uploadFile(docFile, userId);
        SysFile ref = fileService.uploadFile(refFile, userId);

        // 2. 获取规则列表
        List<ReviewRule> rules;
        if (ruleIds != null && !ruleIds.isBlank()) {
            String[] ids = ruleIds.split(",");
            List<Long> idList = new ArrayList<>();
            for (String id : ids) idList.add(Long.parseLong(id.trim()));
            rules = reviewRuleMapper.selectBatchIds(idList);
        } else {
            rules = reviewRuleService.getEnabledRules();
        }

        // 3. 创建任务
        ReviewTask task = new ReviewTask();
        task.setUserId(userId);
        task.setTaskName(taskName != null ? taskName : doc.getOriginalName());
        task.setDocFileId(doc.getId());
        task.setRefFileId(ref.getId());
        task.setTotalRules(rules.size());
        task.setTaskStatus(0); // 待处理
        task.setRetryCount(0);
        reviewTaskMapper.insert(task);

        log.info("创建审核任务: id={}, name={}, rules={}", task.getId(), task.getTaskName(), rules.size());

        ReviewTaskVO vo = toTaskVO(task);
        vo.setDocContent("");
        vo.setResults(List.of());
        return vo;
    }

    @Override
    public void submitTask(Long taskId) {
        // 限流检查
        if (!ReviewCallbackServiceImpl.REVIEW_SEMAPHORE.tryAcquire()) {
            throw new BusinessException(ErrorCode.DOC_TASK_BUSY);
        }

        try {
            ReviewTask task = reviewTaskMapper.selectById(taskId);
            if (task == null) throw new BusinessException(ErrorCode.DOC_NOT_FOUND);

            // 更新状态
            task.setTaskStatus(1); // PDF处理中
            reviewTaskMapper.updateById(task);

            // 获取规则
            List<ReviewRule> rules = reviewRuleService.getEnabledRules();

            // 构建发送给Python的请求
            ReviewAiSubmitDTO submitDTO = new ReviewAiSubmitDTO();
            submitDTO.setTaskId(taskId);
            submitDTO.setCallbackUrl("http://localhost:" + System.getProperty("server.port", "8080")
                    + "/api/review/callback");
            submitDTO.setCallbackToken("xiaozhi-internal-review-token");
            submitDTO.setDocParagraphs(List.of());
            submitDTO.setRefPdfPath(task.getRefFileId().toString());

            // 获取Word段落（简化：由Python直接从文件读取）
            SysFile docFile = fileService.getFileById(task.getDocFileId());
            submitDTO.setDocParagraphs(List.of(
                    new ReviewAiSubmitDTO.ParagraphItem(0, docFile.getFilePath())
            ));

            // 规则列表
            List<ReviewAiSubmitDTO.RuleItem> ruleItems = rules.stream()
                    .map(r -> new ReviewAiSubmitDTO.RuleItem(r.getId(), r.getRuleType(), r.getConfigJson()))
                    .collect(Collectors.toList());
            submitDTO.setRules(ruleItems);

            // 提交给Python
            reviewAiClient.submitReview(submitDTO);

        } catch (Exception e) {
            ReviewCallbackServiceImpl.REVIEW_SEMAPHORE.release();
            // 标记失败
            reviewTaskMapper.updateStatus(taskId, 4, e.getMessage());
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void retryTask(Long taskId) {
        ReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(ErrorCode.DOC_NOT_FOUND);

        // 只允许失败的任务重试
        if (task.getTaskStatus() != 4) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }

        // 删除旧结果
        reviewResultMapper.delete(Wrappers.lambdaQuery(ReviewResult.class)
                .eq(ReviewResult::getTaskId, taskId));

        // 重置状态
        task.setTaskStatus(0);
        task.setRetryCount(task.getRetryCount() + 1);
        task.setErrorMessage(null);
        task.setTotalRules(0);
        task.setPassedRules(0);
        task.setFailedRules(0);
        task.setNotFoundRules(0);
        reviewTaskMapper.updateById(task);

        // 重新提交
        submitTask(taskId);
    }

    @Override
    public List<ReviewTaskListVO> listTasks(Long userId) {
        return reviewTaskMapper.selectList(
                Wrappers.lambdaQuery(ReviewTask.class)
                        .eq(ReviewTask::getUserId, userId)
                        .orderByDesc(ReviewTask::getCreateTime)
        ).stream().map(this::toListVO).collect(Collectors.toList());
    }

    @Override
    public ReviewTaskVO getTaskDetail(Long taskId, Long userId) {
        ReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(ErrorCode.DOC_NOT_FOUND);

        ReviewTaskVO vo = toTaskVO(task);
        vo.setDocContent(task.getDocFileId().toString()); // 前端用fileId加载

        List<ReviewResult> results = reviewResultMapper.selectByTaskId(taskId);
        vo.setResults(results.stream().map(this::toResultVO).collect(Collectors.toList()));

        return vo;
    }

    /**
     * 定时检查超时任务（每60秒）
     * 任务提交后30分钟无回调则标记失败
     */
    @Scheduled(fixedRate = 60000)
    public void checkTimeoutTasks() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(timeoutMinutes);
        List<ReviewTask> timeoutTasks = reviewTaskMapper.selectList(
                Wrappers.lambdaQuery(ReviewTask.class)
                        .in(ReviewTask::getTaskStatus, 1, 2)
                        .lt(ReviewTask::getUpdateTime, deadline));

        for (ReviewTask task : timeoutTasks) {
            log.warn("检测到超时任务: id={}, status={}, updateTime={}",
                    task.getId(), task.getTaskStatus(), task.getUpdateTime());
            task.setTaskStatus(4);
            task.setErrorMessage("审核超时（超过" + timeoutMinutes + "分钟无响应）");
            reviewTaskMapper.updateById(task);
            ReviewCallbackServiceImpl.REVIEW_SEMAPHORE.release();
        }
    }

    private ReviewTaskVO toTaskVO(ReviewTask t) {
        ReviewTaskVO vo = new ReviewTaskVO();
        vo.setId(t.getId());
        vo.setTaskName(t.getTaskName());
        vo.setTotalRules(t.getTotalRules());
        vo.setPassedRules(t.getPassedRules());
        vo.setFailedRules(t.getFailedRules());
        vo.setNotFoundRules(t.getNotFoundRules());
        vo.setTaskStatus(t.getTaskStatus());
        vo.setErrorMessage(t.getErrorMessage());
        vo.setCreateTime(t.getCreateTime() != null ? t.getCreateTime().toString() : "");
        return vo;
    }

    private ReviewTaskListVO toListVO(ReviewTask t) {
        ReviewTaskListVO vo = new ReviewTaskListVO();
        vo.setId(t.getId());
        vo.setTaskName(t.getTaskName());
        vo.setTotalRules(t.getTotalRules());
        vo.setPassedRules(t.getPassedRules());
        vo.setFailedRules(t.getFailedRules());
        vo.setNotFoundRules(t.getNotFoundRules());
        vo.setTaskStatus(t.getTaskStatus());
        vo.setErrorMessage(t.getErrorMessage());
        vo.setCreateTime(t.getCreateTime() != null ? t.getCreateTime().toString() : "");
        return vo;
    }

    private ReviewResultVO toResultVO(ReviewResult r) {
        ReviewResultVO vo = new ReviewResultVO();
        vo.setId(r.getId());
        vo.setRuleId(r.getRuleId());
        vo.setRuleName(r.getRuleName());
        vo.setRuleType(r.getRuleType());
        vo.setResult(r.getResult());
        vo.setDocValue(r.getDocValue());
        vo.setRefValue(r.getRefValue());
        vo.setDetail(r.getDetail());
        return vo;
    }
}
