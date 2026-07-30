package com.xiaozhi.web.module.review.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.config.AiClientConfig;
import com.xiaozhi.web.config.FileUploadConfig;
import com.xiaozhi.web.module.correction.entity.DocParagraph;
import com.xiaozhi.web.module.correction.parse.WordParser;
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
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;

/**
 * 审核任务编排实现（三级队列架构）
 *
 * 设计：
 * ┌─────────────────────────────────────────────────────────┐
 * │ createTask → status=0 (排队中) ← 上限40，不阻塞          │
 * │                                                         │
 * │ QueueConsumer (@Scheduled 10s)                          │
 * │  ├─ 取 status=0 的任务，按时间排序                       │
 * │  ├─ Semaphore.tryAcquire() → 成功:提交Python             │
 * │  │                             失败:下次轮询             │
 * │  └─ 提交成功→status=1；失败→自动放回队列(retry<3)        │
 * │                                                         │
 * │ Python回调 → handleCallback → status=3, release()       │
 * │ 超时扫描 (@Scheduled 60s) → 超时30min→status=4→release()  │
 * └─────────────────────────────────────────────────────────┘
 */
@Slf4j
@Service
public class ReviewTaskServiceImpl implements ReviewTaskService {

    /** 自动重试最大次数 */
    private static final int MAX_AUTO_RETRIES = 3;

    @Value("${review.max-queue:40}")
    private int maxQueue;

    @Value("${review.max-concurrent:4}")
    private int maxConcurrent;

    @Value("${review.timeout-minutes:30}")
    private int timeoutMinutes;

    /** 控制提交到Python的并发量 */
    private Semaphore submitSemaphore;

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

    @Resource
    private FileUploadConfig fileUploadConfig;

    @Resource
    private WordParser wordParser;

    @PostConstruct
    public void init() {
        this.submitSemaphore = new Semaphore(maxConcurrent, true);
        log.info("审核队列初始化: maxQueue={}, maxConcurrent={}", maxQueue, maxConcurrent);
    }

    // ==================== 1. 创建任务（永远成功，上限40） ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReviewTaskVO createTask(String taskName, MultipartFile docFile, MultipartFile refFile,
                                   String ruleIds, Long userId) {
        // 1. 检查队列是否已满
        int pendingCount = reviewTaskMapper.countPendingTasks();
        if (pendingCount >= maxQueue) {
            throw new BusinessException(ErrorCode.DOC_TASK_BUSY);
        }

        // 2. 上传文件
        SysFile doc = fileService.uploadFile(docFile, userId);
        SysFile ref = fileService.uploadFile(refFile, userId);

        // 3. 获取规则列表
        List<ReviewRule> rules;
        if (ruleIds != null && !ruleIds.isBlank()) {
            String[] ids = ruleIds.split(",");
            List<Long> idList = new ArrayList<>();
            for (String id : ids) idList.add(Long.parseLong(id.trim()));
            rules = reviewRuleMapper.selectBatchIds(idList);
        } else {
            rules = reviewRuleService.getEnabledRules();
        }

        // 4. 创建任务（status=0，排队中）
        ReviewTask task = new ReviewTask();
        task.setUserId(userId);
        task.setTaskName(taskName != null ? taskName : doc.getOriginalName());
        task.setDocFileId(doc.getId());
        task.setRefFileId(ref.getId());
        task.setTotalRules(rules.size());
        task.setTaskStatus(0);
        task.setRetryCount(0);
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());
        reviewTaskMapper.insert(task);

        log.info("审核任务已加入队列: id={}, name={}, pending={}/{}",
                task.getId(), task.getTaskName(), pendingCount + 1, maxQueue);

        ReviewTaskVO vo = toTaskVO(task);
        vo.setQueuePosition(pendingCount + 1);
        vo.setDocContent("");
        vo.setResults(List.of());
        return vo;
    }

    // ==================== 2. 队列消费者（每10秒轮询） ====================

    /**
     * 每隔 10 秒扫描排队队列，提交给Python Worker
     * 受 Semaphore(maxConcurrent) 限制，不会超过Python Worker容量
     */
    @Scheduled(fixedDelayString = "${review.queue-poll-ms:10000}")
    public void consumeQueue() {
        // 一次最多取 maxConcurrent 个（如果信号量够了，按需取）
        List<ReviewTask> pending = reviewTaskMapper.selectPendingTasks(maxConcurrent);

        for (ReviewTask task : pending) {
            // 尝试获取信号量——满则停，留到下次轮询
            if (!submitSemaphore.tryAcquire()) {
                log.debug("提交信号量已满，排队任务留待下次: taskId={}", task.getId());
                break;
            }

            try {
                // 更新状态为"提交中"
                task.setTaskStatus(1);
                task.setUpdateTime(LocalDateTime.now());
                reviewTaskMapper.updateById(task);

                // 构建并提交给Python
                ReviewAiSubmitDTO dto = buildSubmitDTO(task);
                reviewAiClient.submitReview(dto);

                log.info("队列消费成功: taskId={}, 已提交Python", task.getId());

            } catch (Exception e) {
                // 提交失败——释放信号量
                submitSemaphore.release();

                String errMsg = e.getMessage() != null ? e.getMessage() : "提交Python失败";

                // 判断是否可自动重试（服务不可达等情况）
                if (isRetryableError(errMsg) && task.getRetryCount() != null && task.getRetryCount() < MAX_AUTO_RETRIES) {
                    // 递增重试计数，放回队列
                    task.setRetryCount(task.getRetryCount() + 1);
                    task.setTaskStatus(0);
                    task.setErrorMessage(null);
                    task.setUpdateTime(LocalDateTime.now());
                    reviewTaskMapper.updateById(task);
                    log.warn("提交失败，放回队列等待重试: taskId={}, retry={}/{}",
                            task.getId(), task.getRetryCount(), MAX_AUTO_RETRIES);
                } else {
                    // 标记最终失败
                    reviewTaskMapper.updateStatus(task.getId(), 4, errMsg);
                    log.error("提交失败已达重试上限，标记失败: taskId={}", task.getId());
                }
            }
        }
    }

    /**
     * 构建提交给Python的请求
     */
    private ReviewAiSubmitDTO buildSubmitDTO(ReviewTask task) {
        List<ReviewRule> rules = reviewRuleService.getEnabledRules();

        ReviewAiSubmitDTO dto = new ReviewAiSubmitDTO();
        dto.setTaskId(task.getId());
        dto.setCallbackUrl("http://localhost:" + System.getProperty("server.port", "8080")
                + "/api/review/callback");
        dto.setCallbackToken("xiaozhi-internal-review-token");
        // PDF文件路径（Python读取做OCR）
        SysFile refFile = fileService.getFileById(task.getRefFileId());
        dto.setRefPdfPath(Paths.get(fileUploadConfig.getPath(), refFile.getFilePath()).toString());

        // Word段落（使用WordParser解析实际文本）
        dto.setDocParagraphs(loadDocParagraphs(task));

        // 规则列表
        dto.setRules(rules.stream()
                .map(r -> new ReviewAiSubmitDTO.RuleItem(r.getId(), r.getRuleType(), r.getConfigJson()))
                .collect(Collectors.toList()));

        return dto;
    }

    /**
     * 解析Word文档为段落列表（供Python AI服务审核）
     */
    private List<ReviewAiSubmitDTO.ParagraphItem> loadDocParagraphs(ReviewTask task) {
        List<ReviewAiSubmitDTO.ParagraphItem> items = new ArrayList<>();
        SysFile docFile = fileService.getFileById(task.getDocFileId());
        Path fullPath = Paths.get(fileUploadConfig.getPath(), docFile.getFilePath());

        try (InputStream is = Files.newInputStream(fullPath)) {
            WordParser.ParseResult result = wordParser.parse(is,
                    docFile.getFileSize() != null ? docFile.getFileSize() : 0L);
            for (DocParagraph para : result.getParagraphs()) {
                items.add(new ReviewAiSubmitDTO.ParagraphItem(
                        para.getParagraphIndex(), para.getContent()));
            }
            log.info("Word文档解析完成: taskId={}, paragraphs={}", task.getId(), items.size());
        } catch (Exception e) {
            log.error("Word文档解析失败: taskId={}, path={}", task.getId(), fullPath, e);
            throw new BusinessException(ErrorCode.DOC_PARSE_FAILED);
        }
        return items;
    }

    /**
     * 判断是否是可自动重试的错误
     */
    private boolean isRetryableError(String msg) {
        if (msg == null) return false;
        String lower = msg.toLowerCase();
        return lower.contains("timeout") || lower.contains("refused")
                || lower.contains("connection") || lower.contains("unreachable")
                || lower.contains("eof") || lower.contains("reset");
    }

    // ==================== 3. 提交（手动触发，仅测试用） ====================

    @Override
    public void submitTask(Long taskId) {
        // 手动触发时，将任务放回队列
        ReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(ErrorCode.DOC_NOT_FOUND);
        if (task.getTaskStatus() != 0 && task.getTaskStatus() != 4) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        task.setTaskStatus(0);
        task.setErrorMessage(null);
        task.setUpdateTime(LocalDateTime.now());
        reviewTaskMapper.updateById(task);
        // QueueConsumer 会在下次轮询时自动处理
        log.info("手动提交触发: taskId={}", taskId);
    }

    // ==================== 4. 手动重试 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void retryTask(Long taskId) {
        ReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(ErrorCode.DOC_NOT_FOUND);
        if (task.getTaskStatus() != 4) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }

        // 清理旧结果
        reviewResultMapper.delete(Wrappers.lambdaQuery(ReviewResult.class)
                .eq(ReviewResult::getTaskId, taskId));

        // 放回队列
        task.setTaskStatus(0);
        task.setRetryCount(task.getRetryCount() != null ? task.getRetryCount() + 1 : 1);
        task.setErrorMessage(null);
        task.setTotalRules(0);
        task.setPassedRules(0);
        task.setFailedRules(0);
        task.setNotFoundRules(0);
        task.setUpdateTime(LocalDateTime.now());
        reviewTaskMapper.updateById(task);

        log.info("手动重试，放回队列: taskId={}", taskId);
    }

    // ==================== 5. 回调释放信号量（被ReviewCallbackService调用） ====================

    /**
     * 回调完成后释放信号量，让队列可以继续消费
     */
    public void releaseSemaphore() {
        submitSemaphore.release();
        // 立即触发一次队列消费
        consumeQueue();
    }

    // ==================== 6. 超时检测（每60秒） ====================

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

            // 可自动重试（放回队列）
            if (task.getRetryCount() != null && task.getRetryCount() < MAX_AUTO_RETRIES) {
                task.setRetryCount(task.getRetryCount() + 1);
                task.setTaskStatus(0);
                task.setErrorMessage(null);
                task.setUpdateTime(LocalDateTime.now());
                reviewTaskMapper.updateById(task);
                log.info("超时任务放回队列重试: taskId={}, retry={}", task.getId(), task.getRetryCount());
            } else {
                // 标记最终失败
                task.setTaskStatus(4);
                task.setErrorMessage("审核超时（超过" + timeoutMinutes + "分钟无响应）");
                reviewTaskMapper.updateById(task);
                submitSemaphore.release();
            }
        }
    }

    // ==================== 7. 查询 ====================

    @Override
    public List<ReviewTaskListVO> listTasks(Long userId) {
        List<ReviewTask> tasks = reviewTaskMapper.selectList(
                Wrappers.lambdaQuery(ReviewTask.class)
                        .eq(ReviewTask::getUserId, userId)
                        .orderByDesc(ReviewTask::getCreateTime));

        // 统计排队位置
        List<ReviewTask> pendingAll = reviewTaskMapper.selectPendingTasks(maxQueue);

        return tasks.stream().map(t -> {
            ReviewTaskListVO vo = toListVO(t);
            // 如果在排队中，计算位置
            if (t.getTaskStatus() == 0) {
                for (int i = 0; i < pendingAll.size(); i++) {
                    if (pendingAll.get(i).getId().equals(t.getId())) {
                        vo.setQueuePosition(i + 1);
                        break;
                    }
                }
            }
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public ReviewTaskVO getTaskDetail(Long taskId, Long userId) {
        ReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null) throw new BusinessException(ErrorCode.DOC_NOT_FOUND);

        ReviewTaskVO vo = toTaskVO(task);
        vo.setDocContent(String.valueOf(task.getDocFileId()));

        List<ReviewResult> results = reviewResultMapper.selectByTaskId(taskId);
        vo.setResults(results.stream().map(this::toResultVO).collect(Collectors.toList()));

        // 排位位置
        if (task.getTaskStatus() == 0) {
            int pos = 1;
            List<ReviewTask> pendingAll = reviewTaskMapper.selectPendingTasks(maxQueue);
            for (ReviewTask p : pendingAll) {
                if (p.getId().equals(task.getId())) {
                    vo.setQueuePosition(pos);
                    break;
                }
                pos++;
            }
        }
        return vo;
    }

    // ==================== VO转换 ====================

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
