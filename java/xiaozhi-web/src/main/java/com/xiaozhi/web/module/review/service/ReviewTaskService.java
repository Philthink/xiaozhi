package com.xiaozhi.web.module.review.service;

import com.xiaozhi.web.module.review.vo.ReviewTaskListVO;
import com.xiaozhi.web.module.review.vo.ReviewTaskVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 审核任务编排服务
 */
public interface ReviewTaskService {

    /** 创建审核任务（上传Word+PDF） */
    ReviewTaskVO createTask(String taskName, MultipartFile docFile, MultipartFile refFile, String ruleIds, Long userId);

    /** 提交任务到Python */
    void submitTask(Long taskId);

    /** 重新审核 */
    void retryTask(Long taskId);

    /** 获取任务列表 */
    List<ReviewTaskListVO> listTasks(Long userId);

    /** 获取任务详情+结果 */
    ReviewTaskVO getTaskDetail(Long taskId, Long userId);
}
