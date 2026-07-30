package com.xiaozhi.web.module.correction.vo;

import lombok.Data;

import java.util.List;

/**
 * 段落视图对象（含关联的句子和纠错）
 */
@Data
public class ParagraphVO {

    private Long id;

    /** 段落序号 */
    private Integer paragraphIndex;

    /** 段落文本 */
    private String content;

    /** 字符数 */
    private Integer charCount;

    /** 该段落内的句子列表 */
    private List<SentenceVO> sentences;

    /** 该段落内的纠错列表 */
    private List<CorrectionVO> corrections;
}
