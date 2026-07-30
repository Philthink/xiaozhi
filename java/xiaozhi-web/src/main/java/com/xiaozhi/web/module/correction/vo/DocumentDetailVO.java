package com.xiaozhi.web.module.correction.vo;

import lombok.Data;

import java.util.List;

/**
 * 文档完整视图（包含所有段落+句子+纠错）
 * 前端根据此数据渲染整个文档预览和错误标记
 */
@Data
public class DocumentDetailVO {

    /** 文档ID */
    private Long id;

    /** 文档标题 */
    private String title;

    /** 文件原始名 */
    private String fileName;

    /** 总段落数 */
    private Integer totalParagraphs;

    /** 总句子数 */
    private Integer totalSentences;

    /** 纠错总数 */
    private Integer totalCorrections;

    /** 已接受数 */
    private Integer acceptedCount;

    /** 已忽略数 */
    private Integer ignoredCount;

    /** 任务状态: 0待提交 1AI处理中 2AI已完成 3已完结 */
    private Integer taskStatus;

    /** 段落列表 */
    private List<ParagraphVO> paragraphs;

    /** 创建时间 */
    private String createTime;
}
