package com.xiaozhi.web.module.correction.vo;

import lombok.Data;

/**
 * 文档列表视图对象（用于历史列表展示）
 */
@Data
public class DocumentListVO {

    /** 文档ID */
    private Long id;

    /** 文档标题 */
    private String title;

    /** 总段落数 */
    private Integer totalParagraphs;

    /** 总纠错数 */
    private Integer totalCorrections;

    /** 已接受数 */
    private Integer acceptedCount;

    /** 已忽略数 */
    private Integer ignoredCount;

    /** 待处理纠错数 */
    private Integer pendingCount;

    /** 任务状态: 0待提交 1AI处理中 2AI已完成 3已完结 */
    private Integer taskStatus;

    /** 创建时间 */
    private String createTime;
}
