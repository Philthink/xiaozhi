package com.xiaozhi.web.module.review.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.common.CurrentUserHolder;
import com.xiaozhi.web.module.review.service.ReviewTaskService;
import com.xiaozhi.web.module.review.vo.ReviewTaskListVO;
import com.xiaozhi.web.module.review.vo.ReviewTaskVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 审核任务 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/review/task")
public class ReviewTaskController {

    @Resource
    private ReviewTaskService reviewTaskService;

    /**
     * 创建审核任务（上传Word + PDF）
     */
    @PostMapping("/create")
    public Result<ReviewTaskVO> createTask(
            @RequestParam("docFile") MultipartFile docFile,
            @RequestParam("refFile") MultipartFile refFile,
            @RequestParam(value = "taskName", required = false) String taskName,
            @RequestParam(value = "ruleIds", required = false) String ruleIds) {
        Long userId = CurrentUserHolder.getUserId();
        ReviewTaskVO vo = reviewTaskService.createTask(taskName, docFile, refFile, ruleIds, userId);
        return Result.success("任务创建成功", vo);
    }

    /**
     * 提交审核任务到Python
     */
    @PostMapping("/{id}/submit")
    public Result<Void> submitTask(@PathVariable(value = "id") Long id) {
        reviewTaskService.submitTask(id);
        return Result.success("审核任务已提交");
    }

    /**
     * 重新审核失败任务
     */
    @PostMapping("/{id}/retry")
    public Result<Void> retryTask(@PathVariable(value = "id") Long id) {
        reviewTaskService.retryTask(id);
        return Result.success("已重新提交审核");
    }

    /**
     * 任务列表
     */
    @GetMapping("/list")
    public Result<List<ReviewTaskListVO>> listTasks() {
        Long userId = CurrentUserHolder.getUserId();
        return Result.success(reviewTaskService.listTasks(userId));
    }

    /**
     * 任务详情+结果
     */
    @GetMapping("/{id}")
    public Result<ReviewTaskVO> getTask(@PathVariable(value = "id") Long id) {
        Long userId = CurrentUserHolder.getUserId();
        return Result.success(reviewTaskService.getTaskDetail(id, userId));
    }
}
