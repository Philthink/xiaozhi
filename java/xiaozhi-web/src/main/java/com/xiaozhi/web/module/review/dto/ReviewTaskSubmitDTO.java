package com.xiaozhi.web.module.review.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

/**
 * 创建审核任务请求（含文件上传）
 */
@Data
public class ReviewTaskSubmitDTO {

    /** 任务名称 */
    private String taskName;

    /** 待审核Word文件 */
    private MultipartFile docFile;

    /** 参考PDF文件 */
    private MultipartFile refFile;

    /** 选中的规则ID列表（逗号分隔），为空则使用全部启用规则 */
    private String ruleIds;
}
